package ua.soran57.resourcefulgolems.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.machine.Blueprint;
import ua.soran57.resourcefulgolems.machine.MultiblockBlock;
//? if <26.2 {
/*import net.minecraft.client.renderer.ShapeRenderer;
*///?}

public final class MultiblockHologram {
    private static @Nullable Blueprint shown;
    private static @Nullable BlockPos anchorCenter;
    private static Direction facing = Direction.NORTH;

    private static final BlockDisplayContext GHOST = BlockDisplayContext.create();

    private MultiblockHologram() {}

    public static boolean isActive() {
        return shown != null && anchorCenter != null;
    }

    public static boolean isActive(Blueprint blueprint) {
        return shown == blueprint && anchorCenter != null;
    }

    public static void clear() {
        shown = null;
        anchorCenter = null;
    }

    public static void activate(Blueprint blueprint) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Direction look = mc.player.getDirection();
        shown = blueprint;
        anchorCenter = mc.player.blockPosition().relative(look, 3).above(blueprint.controller().y());
        facing = look.getOpposite();
        mc.player.sendOverlayMessage(Component.translatable("message.resourcefulgolems.hologram.placed"));
    }

    public static void onSubmitGeometry(SubmitCustomGeometryEvent event) {
        if (shown == null || anchorCenter == null) return;
        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        if (level == null || mc.player == null) {
            clear();
            return;
        }
        if (mc.player.blockPosition().distSqr(anchorCenter) > 48 * 48) {
            clear();
            return;
        }

        Vec3 cam = event.getLevelRenderState().cameraRenderState.pos;
        PoseStack pose = event.getPoseStack();
        SubmitNodeCollector collector = event.getSubmitNodeCollector();
        float pulse = 0.65F + 0.35F * (float) Math.sin((level.getGameTime() % 40) * Math.PI / 20.0);

        BlockState controller = level.getBlockState(anchorCenter);
        boolean formed = controller.is(shown.controllerBlock()) && controller.getValue(MultiblockBlock.FORMED);

        int missing = 0;
        BlockModelRenderState ghost = new BlockModelRenderState();
        for (Blueprint.Cell cell : shown.cells()) {
            if (formed) break;
            BlockPos pos = shown.pos(anchorCenter, facing, cell);
            if (shown.isRight(cell, level, pos)) continue;
            missing++;

            int fillColor = cell.isController() ? 0x5538E68C : cell.isLava() ? 0x55FF7A18 : cell.isDepot() ? 0x55F2B838 : 0;
            int lineColor = cell.isController() ? 0xFF66FFAA : cell.isLava() ? 0xFFFF9A38 : cell.isDepot() ? 0xFFFFD868 : 0x886AEBF5;
            BlockState actual = level.getBlockState(pos);
            boolean wrong = !actual.isAir() && !actual.canBeReplaced();
            if (wrong) {
                int a = (int) (0x45 + 0x45 * pulse);
                fillColor = (a << 24) | 0xFF3232;
                lineColor = 0xFFFF4444;
            }

            pose.pushPose();
            pose.translate(pos.getX() - cam.x, pos.getY() - cam.y, pos.getZ() - cam.z);
//? if >=26.2 {
            collector.submitShapeOutline(pose, Shapes.block(), RenderTypes.lines(), lineColor, 2.0F, false);
//?} else {
            /*final int edge = lineColor;
            collector.submitCustomGeometry(pose, RenderTypes.lines(), (at, consumer) -> {
                PoseStack local = new PoseStack();
                local.last().set(at);
                ShapeRenderer.renderShape(local, consumer, Shapes.block(), 0, 0, 0, edge, 2.0F);
            });
*///?}
            if (fillColor != 0) {
                final int fc = fillColor;
                collector.submitCustomGeometry(pose, RenderTypes.debugFilledBox(), (p, consumer) -> drawBox(p, consumer, fc));
            }
            if (!wrong && !cell.isLava()) {
                pose.translate(0.25F, 0.25F, 0.25F);
                pose.scale(0.5F, 0.5F, 0.5F);
                mc.getBlockModelResolver().update(ghost, shown.stateFor(cell, facing), GHOST);
                ghost.submitMultiLayer(pose, collector, 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
            }
            pose.popPose();
        }

        if (missing == 0) {
            mc.player.playSound(SoundEvents.PLAYER_LEVELUP, 0.7F, 1.35F);
            mc.player.sendOverlayMessage(Component.translatable("message.resourcefulgolems.hologram.complete"));
            clear();
        }
    }

    private static void drawBox(PoseStack.Pose pose, VertexConsumer vc, int argb) {
        float a = ((argb >>> 24) & 0xFF) / 255.0F;
        float r = ((argb >>> 16) & 0xFF) / 255.0F;
        float g = ((argb >>> 8) & 0xFF) / 255.0F;
        float b = (argb & 0xFF) / 255.0F;
        float min = 0.08F, max = 0.92F;

        quad(pose, vc, min, min, min, max, min, min, max, min, max, min, min, max, r, g, b, a);
        quad(pose, vc, min, max, max, max, max, max, max, max, min, min, max, min, r, g, b, a);
        quad(pose, vc, min, min, min, min, max, min, max, max, min, max, min, min, r, g, b, a);
        quad(pose, vc, max, min, max, max, max, max, min, max, max, min, min, max, r, g, b, a);
        quad(pose, vc, min, min, max, min, max, max, min, max, min, min, min, min, r, g, b, a);
        quad(pose, vc, max, min, min, max, max, min, max, max, max, max, min, max, r, g, b, a);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer vc,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float x4, float y4, float z4,
                             float r, float g, float b, float a) {
        vc.addVertex(pose, x1, y1, z1).setColor(r, g, b, a);
        vc.addVertex(pose, x2, y2, z2).setColor(r, g, b, a);
        vc.addVertex(pose, x3, y3, z3).setColor(r, g, b, a);
        vc.addVertex(pose, x4, y4, z4).setColor(r, g, b, a);
    }
}
