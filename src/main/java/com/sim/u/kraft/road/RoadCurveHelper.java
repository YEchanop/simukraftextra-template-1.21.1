package com.sim.u.kraft.road;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 道路曲线计算工具。
 * 提供贝塞尔曲线和圆弧的采样点计算，用于沿曲线路径放置截面。
 */
public class RoadCurveHelper {

    /**
     * 计算二次贝塞尔曲线的采样点列表。
     * @param start 起点（世界坐标）
     * @param control 控制点（世界坐标）
     * @param end 终点（世界坐标）
     * @param segments 采样段数（越大越平滑）
     * @return 采样点列表（包含位置和方向）
     */
    public static List<PathPoint> computeBezier(Vec3 start, Vec3 control, Vec3 end, int segments) {
        List<PathPoint> points = new ArrayList<>();
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            // 二次贝塞尔公式: B(t) = (1-t)²P0 + 2(1-t)tP1 + t²P2
            double x = (1 - t) * (1 - t) * start.x + 2 * (1 - t) * t * control.x + t * t * end.x;
            double y = (1 - t) * (1 - t) * start.y + 2 * (1 - t) * t * control.y + t * t * end.y;
            double z = (1 - t) * (1 - t) * start.z + 2 * (1 - t) * t * control.z + t * t * end.z;

            // 切线方向（导数）: B'(t) = 2(1-t)(P1-P0) + 2t(P2-P1)
            double dx = 2 * (1 - t) * (control.x - start.x) + 2 * t * (end.x - control.x);
            double dz = 2 * (1 - t) * (control.z - start.z) + 2 * t * (end.z - control.z);

            // 计算方向角度（弧度）
            float yaw = (float) Math.atan2(-dx, dz);

            points.add(new PathPoint(new Vec3(x, y, z), yaw));
        }
        return points;
    }

    /**
     * 计算圆弧的采样点列表。
     * @param center 圆心（世界坐标）
     * @param radius 半径
     * @param startAngle 起始角度（弧度，0=北/负Z方向，顺时针增加）
     * @param sweepAngle 扫过角度（弧度，正数=顺时针）
     * @param segments 采样段数
     * @return 采样点列表
     */
    public static List<PathPoint> computeArc(Vec3 center, double radius, float startAngle, float sweepAngle, int segments) {
        List<PathPoint> points = new ArrayList<>();
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            float angle = startAngle + sweepAngle * (float) t;

            // 圆弧坐标（XZ平面）
            double x = center.x + radius * Math.sin(angle);
            double z = center.z - radius * Math.cos(angle);
            double y = center.y;

            // 切线方向（圆弧的切线始终垂直于半径）
            float yaw = angle + (float) Math.PI / 2 * Math.signum(sweepAngle);

            points.add(new PathPoint(new Vec3(x, y, z), yaw));
        }
        return points;
    }

    /**
     * 根据方向和长度生成默认的贝塞尔控制点。
     * 控制点在起点前方1/3处，向右偏移一定距离形成弯道。
     *
     * @param start 起点
     * @param direction 起始方向
     * @param length 道路长度
     * @param curvature 弯曲程度（0.0=直线，1.0=90度弯，-1.0=反向弯）
     * @return 控制点
     */
    public static Vec3 generateBezierControlPoint(BlockPos start, Direction direction, int length, double curvature) {
        int dx = direction.getStepX();
        int dz = direction.getStepZ();
        // 垂直方向（右侧）
        int crossX = -dz;
        int crossZ = dx;

        // 控制点在1/2长度处，向右偏移
        double offset = length * 0.5 * curvature;
        return new Vec3(
                start.getX() + dx * length * 0.5 + crossX * offset,
                start.getY(),
                start.getZ() + dz * length * 0.5 + crossZ * offset
        );
    }

    /**
     * 根据方向和参数生成圆弧参数。
     *
     * @param start 起点
     * @param direction 起始方向
     * @param radius 半径
     * @param angleDegrees 弯曲角度（度数，正=右转，负=左转）
     * @return 圆弧参数 [centerX, centerZ, startAngle, sweepAngle]
     */
    public static double[] generateArcParams(BlockPos start, Direction direction, double radius, double angleDegrees) {
        int dx = direction.getStepX();
        int dz = direction.getStepZ();
        // 垂直方向（右侧）
        int crossX = -dz;
        int crossZ = dx;

        // 圆心在右侧（正角度=右转）或左侧（负角度=左转）
        double sign = Math.signum(angleDegrees);
        double centerX = start.getX() + crossX * radius * sign;
        double centerZ = start.getZ() + crossZ * radius * sign;

        // 起始角度（从圆心看向起点的方向）
        double startAngle = Math.atan2(start.getX() - centerX, -(start.getZ() - centerZ));

        // 扫过角度（弧度）
        double sweepAngle = Math.toRadians(angleDegrees);

        return new double[]{centerX, centerZ, startAngle, sweepAngle};
    }

    /**
     * 将路径点列表离散化为方块位置列表（体素化）。
     * 沿路径采样，在每个采样点放置截面，去除重复位置。
     *
     * @param pathPoints 路径采样点
     * @return 离散化的方块位置和方向列表
     */
    public static List<PathNode> discretizePath(List<PathPoint> pathPoints) {
        List<PathNode> nodes = new ArrayList<>();
        if (pathPoints.isEmpty()) return nodes;

        // 将连续路径离散化为1格间隔的节点
        PathPoint prev = pathPoints.get(0);
        nodes.add(new PathNode(BlockPos.containing(prev.pos), prev.yaw));

        for (int i = 1; i < pathPoints.size(); i++) {
            PathPoint curr = pathPoints.get(i);
            BlockPos prevPos = BlockPos.containing(prev.pos);
            BlockPos currPos = BlockPos.containing(curr.pos);

            // 如果方块位置变化了，添加新节点
            if (!currPos.equals(prevPos)) {
                // 插值中间节点（确保不跳格）
                BlockPos diff = currPos.subtract(prevPos);
                int dist = Math.abs(diff.getX()) + Math.abs(diff.getY()) + Math.abs(diff.getZ());
                if (dist > 1) {
                    // 需要插值
                    int steps = Math.max(Math.abs(diff.getX()), Math.max(Math.abs(diff.getY()), Math.abs(diff.getZ())));
                    for (int s = 1; s <= steps; s++) {
                        double frac = (double) s / steps;
                        Vec3 interp = prev.pos.lerp(curr.pos, frac);
                        float interpYaw = prev.yaw + (curr.yaw - prev.yaw) * (float) frac;
                        BlockPos interpPos = BlockPos.containing(interp);
                        // 避免重复
                        if (nodes.isEmpty() || !nodes.get(nodes.size() - 1).pos.equals(interpPos)) {
                            nodes.add(new PathNode(interpPos, interpYaw));
                        }
                    }
                } else {
                    nodes.add(new PathNode(currPos, curr.yaw));
                }
            }
            prev = curr;
        }

        return nodes;
    }

    /**
     * 路径采样点（位置+方向）
     */
    public static class PathPoint {
        public final Vec3 pos;
        public final float yaw; // 方向角（弧度）

        public PathPoint(Vec3 pos, float yaw) {
            this.pos = pos;
            this.yaw = yaw;
        }
    }

    /**
     * 离散化路径节点（方块位置+方向）
     */
    public static class PathNode {
        public final BlockPos pos;
        public final float yaw; // 方向角（弧度）

        public PathNode(BlockPos pos, float yaw) {
            this.pos = pos;
            this.yaw = yaw;
        }
    }
}
