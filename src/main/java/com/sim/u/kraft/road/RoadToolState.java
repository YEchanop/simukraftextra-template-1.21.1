package com.sim.u.kraft.road;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 道路工具的运行时状态。
 * 服务端：存储玩家框选的两个对角点。
 * 客户端：存储预览方向、长度、当前模板、坡度和曲线参数。
 */
public class RoadToolState {

    public record Selection(BlockPos pos1, BlockPos pos2) {
        public Selection withPos2(BlockPos p2) {
            return new Selection(pos1, p2);
        }
    }

    // 服务端：玩家框选状态
    private static final Map<UUID, Selection> selections = new HashMap<>();

    public static Selection getSelection(UUID playerId) {
        return selections.get(playerId);
    }

    public static void setSelection(UUID playerId, Selection sel) {
        selections.put(playerId, sel);
    }

    public static void clearSelection(UUID playerId) {
        selections.remove(playerId);
    }

    // 客户端：预览状态
    private static Direction previewDirection = Direction.NORTH;
    private static int previewLength = 10;
    private static String currentTemplateId = "two_lane_road";
    private static int templateIndex = 0;

    // 坡度参数
    private static SlopeMode slopeMode = SlopeMode.FLAT;
    private static double slopeAngle = 0; // 度数，FIXED_ANGLE模式使用

    // 曲线参数
    private static CurveMode curveMode = CurveMode.STRAIGHT;
    private static double curvature = 0.5; // BEZIER弯曲程度 0~1
    private static double arcRadius = 10; // ARC半径

    public static Direction getPreviewDirection() { return previewDirection; }
    public static void setPreviewDirection(Direction dir) { previewDirection = dir; }

    public static int getPreviewLength() { return previewLength; }
    public static void setPreviewLength(int len) { previewLength = Math.max(1, len); }
    public static void addPreviewLength(int delta) { previewLength = Math.max(1, previewLength + delta); }

    public static String getCurrentTemplateId() { return currentTemplateId; }
    public static void setCurrentTemplateId(String id) { currentTemplateId = id; }

    // 坡度
    public static SlopeMode getSlopeMode() { return slopeMode; }
    public static void setSlopeMode(SlopeMode mode) { slopeMode = mode; }
    public static void cycleSlopeMode() {
        slopeMode = SlopeMode.values()[(slopeMode.ordinal() + 1) % SlopeMode.values().length];
    }

    public static double getSlopeAngle() { return slopeAngle; }
    public static void setSlopeAngle(double angle) { slopeAngle = Math.max(-45, Math.min(45, angle)); }
    public static void addSlopeAngle(double delta) { slopeAngle = Math.max(-45, Math.min(45, slopeAngle + delta)); }

    // 曲线
    public static CurveMode getCurveMode() { return curveMode; }
    public static void setCurveMode(CurveMode mode) { curveMode = mode; }
    public static void cycleCurveMode() {
        curveMode = CurveMode.values()[(curveMode.ordinal() + 1) % CurveMode.values().length];
    }

    public static double getCurvature() { return curvature; }
    public static void setCurvature(double c) { curvature = Math.max(-1, Math.min(1, c)); }
    public static void addCurvature(double delta) { curvature = Math.max(-1, Math.min(1, curvature + delta)); }

    public static double getArcRadius() { return arcRadius; }
    public static void setArcRadius(double r) { arcRadius = Math.max(3, Math.min(50, r)); }
    public static void addArcRadius(double delta) { arcRadius = Math.max(3, Math.min(50, arcRadius + delta)); }

    /** 循环切换模板 */
    public static void cycleTemplate() {
        var templates = RoadTemplateManager.getAll().stream().toList();
        if (templates.isEmpty()) return;
        templateIndex = (templateIndex + 1) % templates.size();
        currentTemplateId = templates.get(templateIndex).id();
    }
}
