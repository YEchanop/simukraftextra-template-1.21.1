package com.sim.u.kraft.road;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.Map;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = com.sim.u.kraft.extra.SimUKraftExtra.MODID, value = Dist.CLIENT)
public class RoadPreviewRenderer {

    private static boolean active = false;
    private static RoadTemplate template;
    private static BlockPos origin;
    private static Direction direction;
    private static int length;
    private static BlockPos previewOffset = BlockPos.ZERO;

    // 坡度和曲线参数
    private static SlopeMode slopeMode = SlopeMode.FLAT;
    private static double slopeAngle = 0;
    private static CurveMode curveMode = CurveMode.STRAIGHT;
    private static double curvature = 0.5;
    private static double arcRadius = 10;

    public static boolean isActive() { return active; }

    public static void start(RoadTemplate t, BlockPos o, Direction d, int l) {
        template = t;
        origin = o;
        direction = d;
        length = l;
        previewOffset = BlockPos.ZERO;
        // 从 RoadToolState 读取坡度和曲线参数
        slopeMode = RoadToolState.getSlopeMode();
        slopeAngle = RoadToolState.getSlopeAngle();
        curveMode = RoadToolState.getCurveMode();
        curvature = RoadToolState.getCurvature();
        arcRadius = RoadToolState.getArcRadius();
        active = true;
    }

    public static void stop() {
        active = false;
    }

    public static void updateDirection(Direction d) {
        direction = d;
    }

    public static void rotateDirection() {
        direction = switch (direction) {
            case NORTH -> Direction.EAST;
            case EAST -> Direction.SOUTH;
            case SOUTH -> Direction.WEST;
            case WEST -> Direction.NORTH;
            default -> direction;
        };
    }

    public static void updateLength(int l) {
        length = Math.max(1, Math.min(256, l));
    }

    public static void addLength(int delta) {
        length = Math.max(1, Math.min(256, length + delta));
    }

    public static Direction getDirection() { return direction; }
    public static int getLength() { return length; }
    public static RoadTemplate getTemplate() { return template; }

    // 坡度参数
    public static SlopeMode getSlopeMode() { return slopeMode; }
    public static void setSlopeMode(SlopeMode mode) { slopeMode = mode; RoadToolState.setSlopeMode(mode); }
    public static void cycleSlopeMode() {
        slopeMode = SlopeMode.values()[(slopeMode.ordinal() + 1) % SlopeMode.values().length];
        RoadToolState.setSlopeMode(slopeMode);
    }

    public static double getSlopeAngle() { return slopeAngle; }
    public static void setSlopeAngle(double angle) { slopeAngle = angle; RoadToolState.setSlopeAngle(angle); }
    public static void addSlopeAngle(double delta) { slopeAngle = Math.max(-45, Math.min(45, slopeAngle + delta)); RoadToolState.setSlopeAngle(slopeAngle); }

    // 曲线参数
    public static CurveMode getCurveMode() { return curveMode; }
    public static void setCurveMode(CurveMode mode) { curveMode = mode; RoadToolState.setCurveMode(mode); }
    public static void cycleCurveMode() {
        curveMode = CurveMode.values()[(curveMode.ordinal() + 1) % CurveMode.values().length];
        RoadToolState.setCurveMode(curveMode);
    }

    public static double getCurvature() { return curvature; }
    public static void setCurvature(double c) { curvature = c; RoadToolState.setCurvature(c); }
    public static void addCurvature(double delta) { curvature = Math.max(-1, Math.min(1, curvature + delta)); RoadToolState.setCurvature(curvature); }

    public static double getArcRadius() { return arcRadius; }
    public static void setArcRadius(double r) { arcRadius = r; RoadToolState.setArcRadius(r); }
    public static void addArcRadius(double delta) { arcRadius = Math.max(3, Math.min(50, arcRadius + delta)); RoadToolState.setArcRadius(arcRadius); }

    // 预览位置移动（沿世界坐标轴）
    public static void moveForward() { previewOffset = previewOffset.relative(direction); }
    public static void moveBack()    { previewOffset = previewOffset.relative(direction.getOpposite()); }
    public static void moveLeft() {
        Direction left = switch (direction) {
            case NORTH -> Direction.WEST;
            case SOUTH -> Direction.EAST;
            case EAST -> Direction.NORTH;
            case WEST -> Direction.SOUTH;
            default -> direction;
        };
        previewOffset = previewOffset.relative(left);
    }
    public static void moveRight() {
        Direction right = switch (direction) {
            case NORTH -> Direction.EAST;
            case SOUTH -> Direction.WEST;
            case EAST -> Direction.SOUTH;
            case WEST -> Direction.NORTH;
            default -> direction;
        };
        previewOffset = previewOffset.relative(right);
    }
    public static void moveUp()   { previewOffset = previewOffset.above(); }
    public static void moveDown() { previewOffset = previewOffset.below(); }

    public static void confirm() {
        if (template != null && origin != null) {
            BlockPos finalOrigin = origin.offset(previewOffset);
            com.sim.u.kraft.road.network.CreateRoadTaskPacket.send(
                    template.id(), finalOrigin, direction, length,
                    slopeMode, slopeAngle, curveMode, curvature, arcRadius);
        }
        stop();
    }

    @SubscribeEvent
    @SuppressWarnings("deprecation")
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!active || template == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        // 使用完整参数生成方块
        Map<BlockPos, BlockState> blocks = RoadStretchService.generateBlocks(
                template, origin.offset(previewOffset), direction, length,
                slopeMode, slopeAngle, curveMode, curvature, arcRadius,
                mc.level);

        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();
        Vec3 cameraPos = event.getCamera().getPosition();

        BlockRenderDispatcher blockRenderer = mc.getBlockRenderer();

        for (Map.Entry<BlockPos, BlockState> entry : blocks.entrySet()) {
            BlockPos pos = entry.getKey();
            BlockState state = entry.getValue();
            if (state.isAir()) continue;

            double px = pos.getX() - cameraPos.x;
            double py = pos.getY() - cameraPos.y;
            double pz = pos.getZ() - cameraPos.z;

            poseStack.pushPose();
            poseStack.translate(px, py, pz);

            blockRenderer.renderSingleBlock(state, poseStack, bufferSource,
                    net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);

            poseStack.popPose();
        }

        bufferSource.endBatch();

        // 叠加线框轮廓，增强可视性
        VertexConsumer lineConsumer = bufferSource.getBuffer(RenderType.lines());
        for (Map.Entry<BlockPos, BlockState> entry : blocks.entrySet()) {
            BlockPos pos = entry.getKey();
            BlockState state = entry.getValue();
            if (state.isAir()) continue;

            double px = pos.getX() - cameraPos.x;
            double py = pos.getY() - cameraPos.y;
            double pz = pos.getZ() - cameraPos.z;

            LevelRenderer.renderLineBox(poseStack, lineConsumer,
                    px, py, pz, px + 1, py + 1, pz + 1,
                    1.0F, 0.85F, 0.0F, 0.6F);
        }
        bufferSource.endBatch(RenderType.lines());
    }
}
