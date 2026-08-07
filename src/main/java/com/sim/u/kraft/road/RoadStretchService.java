package com.sim.u.kraft.road;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * 道路线段拉伸服务。
 * 将截面模板沿指定方向拉伸，生成方块放置列表。
 * 支持坡度地形适配和曲线弯道。
 */
public class RoadStretchService {

    /**
     * 生成道路拉伸后的所有方块位置和状态（直线水平，默认模式）。
     */
    public static Map<BlockPos, BlockState> generateBlocks(RoadTemplate template, BlockPos origin, Direction direction, int length) {
        return generateBlocks(template, origin, direction, length, SlopeMode.FLAT, 0, CurveMode.STRAIGHT, 0, 0, null);
    }

    /**
     * 生成道路拉伸后的所有方块位置和状态（完整参数）。
     * @param template 截面模板
     * @param origin 起始位置（截面左下角）
     * @param direction 拉伸方向（NORTH/SOUTH/EAST/WEST）
     * @param length 拉伸长度（格）
     * @param slopeMode 坡度模式
     * @param slopeAngle 坡度角度（仅FIXED_ANGLE模式，度数，正=上升，负=下降）
     * @param curveMode 曲线模式
     * @param curvature 弯曲程度（BEZIER模式：0~1，0=直线，1=90度弯）
     * @param arcRadius 圆弧半径（ARC模式，格）
     * @param level 世界引用（TERRAIN模式需要，可为null）
     * @return BlockPos -> BlockState 的映射
     */
    public static Map<BlockPos, BlockState> generateBlocks(
            RoadTemplate template, BlockPos origin, Direction direction, int length,
            SlopeMode slopeMode, double slopeAngle,
            CurveMode curveMode, double curvature, double arcRadius,
            Level level) {

        if (curveMode == CurveMode.STRAIGHT) {
            // 直线模式
            return generateStraightBlocks(template, origin, direction, length, slopeMode, slopeAngle, level);
        } else {
            // 曲线模式
            return generateCurveBlocks(template, origin, direction, length, slopeMode, slopeAngle, curveMode, curvature, arcRadius, level);
        }
    }

    /**
     * 直线模式生成方块
     */
    private static Map<BlockPos, BlockState> generateStraightBlocks(
            RoadTemplate template, BlockPos origin, Direction direction, int length,
            SlopeMode slopeMode, double slopeAngle, Level level) {

        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();

        int dx = direction.getStepX();
        int dz = direction.getStepZ();
        int crossDx = -dz;
        int crossDz = dx;

        BlockPos off = template.originOffset();
        int offX = crossDx * off.getX() + dx * off.getZ();
        int offY = off.getY();
        int offZ = crossDz * off.getX() + dz * off.getZ();

        List<RoadTemplate.TemplateBlock> allBlocks = template.getAllBlocks();

        for (int i = 0; i < length; i++) {
            int baseX = origin.getX() + dx * i + offX;
            int baseZ = origin.getZ() + dz * i + offZ;

            // 计算当前格的Y偏移（坡度）
            int yOffset = calculateSlopeYOffset(i, slopeMode, slopeAngle, baseX, origin.getY(), baseZ, direction, level);

            for (RoadTemplate.TemplateBlock tb : allBlocks) {
                if (tb.state().isAir()) continue;
                if (tb.period() > 1 && (i - tb.z() + 10000) % tb.period() != 0) continue;

                int blockX = baseX + crossDx * tb.x() + dx * tb.z();
                int blockY = yOffset + tb.y() + offY;
                int blockZ = baseZ + crossDz * tb.x() + dz * tb.z();

                BlockState state = tb.state();

                // 坡度适配：将平面方块替换为斜坡/阶梯
                if (slopeMode != SlopeMode.FLAT && tb.y() == 0 && isSurfaceBlock(tb, template)) {
                    state = adaptBlockForSlope(state, i, slopeMode, slopeAngle, direction, baseX, origin.getY(), baseZ, level);
                }

                blocks.put(new BlockPos(blockX, blockY, blockZ), state);

                // 地形适配：填充下方空隙
                if (slopeMode == SlopeMode.TERRAIN && level != null && tb.y() == 0 && isSurfaceBlock(tb, template)) {
                    int groundY = getGroundY(level, blockX, blockZ, blockY);
                    fillBelow(blocks, blockX, blockY, blockZ, groundY, state);
                }
            }
        }
        return blocks;
    }

    /**
     * 曲线模式生成方块
     */
    private static Map<BlockPos, BlockState> generateCurveBlocks(
            RoadTemplate template, BlockPos origin, Direction direction, int length,
            SlopeMode slopeMode, double slopeAngle,
            CurveMode curveMode, double curvature, double arcRadius,
            Level level) {

        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();

        // 生成曲线路径
        List<RoadCurveHelper.PathNode> pathNodes;

        if (curveMode == CurveMode.BEZIER) {
            Vec3 start = Vec3.atBottomCenterOf(origin);
            Vec3 end = start.add(direction.getStepX() * length, 0, direction.getStepZ() * length);
            Vec3 control = RoadCurveHelper.generateBezierControlPoint(origin, direction, length, curvature);
            List<RoadCurveHelper.PathPoint> pathPoints = RoadCurveHelper.computeBezier(start, control, end, length * 4);
            pathNodes = RoadCurveHelper.discretizePath(pathPoints);
        } else if (curveMode == CurveMode.ARC) {
            double arcAngle = curvature * 90; // curvature 0~1 映射到 0~90度
            double[] arcParams = RoadCurveHelper.generateArcParams(origin, direction, arcRadius, arcAngle);
            Vec3 center = new Vec3(arcParams[0], origin.getY(), arcParams[1]);
            double startAngle = arcParams[2];
            double sweepAngle = arcParams[3];
            List<RoadCurveHelper.PathPoint> pathPoints = RoadCurveHelper.computeArc(center, arcRadius, (float) startAngle, (float) sweepAngle, length * 4);
            pathNodes = RoadCurveHelper.discretizePath(pathPoints);
        } else {
            return blocks;
        }

        // 沿曲线路径放置截面
        int crossDx = -direction.getStepZ();
        int crossDz = direction.getStepX();

        List<RoadTemplate.TemplateBlock> allBlocks = template.getAllBlocks();

        for (RoadCurveHelper.PathNode node : pathNodes) {
            // 计算截面方向（基于路径方向角）
            float yaw = node.yaw;
            // 将yaw转换为截面方向向量
            double fwdX = -Math.sin(yaw);
            double fwdZ = Math.cos(yaw);
            // 截面宽度方向（垂直于前进方向）
            double rightX = Math.cos(yaw);
            double rightZ = Math.sin(yaw);

            // 坡度Y偏移
            int yOffset = node.pos.getY();

            for (RoadTemplate.TemplateBlock tb : allBlocks) {
                if (tb.state().isAir()) continue;

                // 将截面坐标转换到世界坐标
                // tb.x = 截面宽度方向，tb.z = 截面前进方向（曲线中忽略，因为路径已处理前进方向）
                double worldX = node.pos.getX() + rightX * tb.x() + fwdX * tb.z();
                double worldY = yOffset + tb.y();
                double worldZ = node.pos.getZ() + rightZ * tb.x() + fwdZ * tb.z();

                BlockPos blockPos = BlockPos.containing(worldX, worldY, worldZ);
                blocks.put(blockPos, tb.state());
            }
        }

        return blocks;
    }

    /**
     * 计算坡度Y偏移
     */
    private static int calculateSlopeYOffset(int stepIndex, SlopeMode slopeMode, double slopeAngle,
                                              int worldX, int baseY, int worldZ, Direction direction, Level level) {
        switch (slopeMode) {
            case FLAT:
                return baseY;

            case TERRAIN:
                if (level != null) {
                    return getGroundY(level, worldX, worldZ, baseY);
                }
                return baseY;

            case FIXED_ANGLE:
                // 角度转斜率：每格上升 = tan(angle) 格
                // 简化：每N格上升1格
                double tanAngle = Math.tan(Math.toRadians(Math.abs(slopeAngle)));
                int yOffset = (int) Math.round(stepIndex * tanAngle);
                return slopeAngle > 0 ? baseY + yOffset : baseY - yOffset;

            default:
                return baseY;
        }
    }

    /**
     * 获取地面高度（从指定位置向下搜索第一个实体方块）
     */
    private static int getGroundY(Level level, int x, int z, int startY) {
        for (int y = startY + 10; y >= level.getMinBuildHeight(); y--) {
            BlockState state = level.getBlockState(new BlockPos(x, y, z));
            if (!state.isAir() && !state.isFlammable(level, new BlockPos(x, y, z), Direction.UP)) {
                return y + 1; // 地面上方一格
            }
        }
        return startY;
    }

    /**
     * 判断方块是否为路面表层方块（y==0 且在截面范围内）
     */
    private static boolean isSurfaceBlock(RoadTemplate.TemplateBlock tb, RoadTemplate template) {
        return tb.y() == 0 && tb.z() == 0;
    }

    /**
     * 将方块适配为斜坡方块（阶梯或半砖）
     */
    private static BlockState adaptBlockForSlope(BlockState original, int stepIndex, SlopeMode slopeMode,
                                                   double slopeAngle, Direction direction,
                                                   int worldX, int baseY, int worldZ, Level level) {
        if (slopeMode == SlopeMode.FLAT) return original;

        // 计算当前格和下一格的高度差
        int currentY = calculateSlopeYOffset(stepIndex, slopeMode, slopeAngle, worldX, baseY, worldZ, direction, level);
        int nextX = worldX + direction.getStepX();
        int nextZ = worldZ + direction.getStepZ();
        int nextY = calculateSlopeYOffset(stepIndex + 1, slopeMode, slopeAngle, nextX, baseY, nextZ, direction, level);

        int diff = nextY - currentY;

        if (diff == 0) return original; // 水平，不需要适配

        // 高度差1格：使用楼梯方块
        if (Math.abs(diff) == 1) {
            // 尝试找到对应的楼梯方块
            BlockState stairState = findStairForBlock(original, direction, diff > 0);
            if (stairState != null) return stairState;

            // 没有对应楼梯，使用半砖
            BlockState slabState = findSlabForBlock(original, diff > 0 ? SlabType.BOTTOM : SlabType.TOP);
            if (slabState != null) return slabState;
        }

        // 高度差大于1格：使用阶梯式（每格放一个楼梯）
        if (Math.abs(diff) >= 2) {
            BlockState stairState = findStairForBlock(original, direction, diff > 0);
            if (stairState != null) return stairState;
        }

        return original;
    }

    /**
     * 查找方块对应的楼梯方块
     */
    private static BlockState findStairForBlock(BlockState original, Direction facing, boolean ascending) {
        // 常见方块到楼梯的映射
        net.minecraft.world.level.block.Block block = original.getBlock();
        net.minecraft.world.level.block.Block stairBlock = null;

        // 石头系列
        if (block == Blocks.STONE || block == Blocks.SMOOTH_STONE) stairBlock = Blocks.STONE_STAIRS;
        else if (block == Blocks.COBBLESTONE) stairBlock = Blocks.COBBLESTONE_STAIRS;
        else if (block == Blocks.STONE_BRICKS) stairBlock = Blocks.STONE_BRICK_STAIRS;
        else if (block == Blocks.POLISHED_ANDESITE) stairBlock = Blocks.POLISHED_ANDESITE_STAIRS;
        // 木头系列
        else if (block == Blocks.OAK_PLANKS) stairBlock = Blocks.OAK_STAIRS;
        else if (block == Blocks.SPRUCE_PLANKS) stairBlock = Blocks.SPRUCE_STAIRS;
        else if (block == Blocks.BIRCH_PLANKS) stairBlock = Blocks.BIRCH_STAIRS;
        else if (block == Blocks.DARK_OAK_PLANKS) stairBlock = Blocks.DARK_OAK_STAIRS;
        // 其他
        else if (block == Blocks.BRICKS) stairBlock = Blocks.BRICK_STAIRS;
        else if (block == Blocks.SANDSTONE) stairBlock = Blocks.SANDSTONE_STAIRS;
        else if (block == Blocks.QUARTZ_BLOCK) stairBlock = Blocks.QUARTZ_STAIRS;
        else if (block == Blocks.PRISMARINE) stairBlock = Blocks.PRISMARINE_STAIRS;
        else if (block == Blocks.NETHER_BRICKS) stairBlock = Blocks.NETHER_BRICK_STAIRS;
        else if (block == Blocks.PURPUR_BLOCK) stairBlock = Blocks.PURPUR_STAIRS;
        // 默认使用石楼梯
        else stairBlock = Blocks.STONE_STAIRS;

        if (stairBlock != null && stairBlock instanceof StairBlock) {
            Direction stairFacing = ascending ? facing : facing.getOpposite();
            return stairBlock.defaultBlockState()
                    .setValue(StairBlock.FACING, stairFacing)
                    .setValue(StairBlock.HALF, ascending ? Half.BOTTOM : Half.TOP);
        }
        return null;
    }

    /**
     * 查找方块对应的半砖方块
     */
    private static BlockState findSlabForBlock(BlockState original, SlabType type) {
        net.minecraft.world.level.block.Block block = original.getBlock();
        net.minecraft.world.level.block.Block slabBlock = null;

        if (block == Blocks.STONE || block == Blocks.SMOOTH_STONE) slabBlock = Blocks.SMOOTH_STONE_SLAB;
        else if (block == Blocks.COBBLESTONE) slabBlock = Blocks.COBBLESTONE_SLAB;
        else if (block == Blocks.STONE_BRICKS) slabBlock = Blocks.STONE_BRICK_SLAB;
        else if (block == Blocks.OAK_PLANKS) slabBlock = Blocks.OAK_SLAB;
        else if (block == Blocks.SPRUCE_PLANKS) slabBlock = Blocks.SPRUCE_SLAB;
        else if (block == Blocks.BIRCH_PLANKS) slabBlock = Blocks.BIRCH_SLAB;
        else if (block == Blocks.SANDSTONE) slabBlock = Blocks.SANDSTONE_SLAB;
        else if (block == Blocks.QUARTZ_BLOCK) slabBlock = Blocks.QUARTZ_SLAB;
        else if (block == Blocks.BRICKS) slabBlock = Blocks.BRICK_SLAB;
        else slabBlock = Blocks.STONE_SLAB;

        if (slabBlock != null && slabBlock instanceof SlabBlock) {
            return slabBlock.defaultBlockState().setValue(SlabBlock.TYPE, type);
        }
        return null;
    }

    /**
     * 填充下方空隙（地形适配时使用）
     */
    private static void fillBelow(Map<BlockPos, BlockState> blocks, int x, int surfaceY, int z, int groundY, BlockState surfaceState) {
        if (groundY >= surfaceY) return; // 不需要填充

        // 使用路面方块的材质填充下方
        BlockState fillState = getFillBlock(surfaceState);
        for (int y = groundY; y < surfaceY; y++) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!blocks.containsKey(pos)) {
                blocks.put(pos, fillState);
            }
        }
    }

    /**
     * 获取填充方块（路面下方使用泥土/石头）
     */
    private static BlockState getFillBlock(BlockState surfaceState) {
        // 简单策略：路面下方用圆石填充
        return Blocks.COBBLESTONE.defaultBlockState();
    }

    /**
     * 计算道路拉伸后的材料需求（按Item统计，忽略BlockState属性差异，支持period周期方块）
     */
    public static Map<net.minecraft.world.item.Item, Integer> calculateItemMaterials(RoadTemplate template, int length) {
        Map<net.minecraft.world.item.Item, Integer> materials = new LinkedHashMap<>();
        for (RoadTemplate.TemplateBlock tb : template.getAllBlocks()) {
            if (!tb.state().isAir()) {
                int count;
                if (tb.period() > 1) {
                    count = Math.max(0, (length - tb.z() + tb.period() - 1) / tb.period());
                } else {
                    count = length;
                }
                if (count > 0) {
                    net.minecraft.world.item.Item item = tb.state().getBlock().asItem();
                    if (item != net.minecraft.world.item.Items.AIR) {
                        materials.merge(item, count, Integer::sum);
                    }
                }
            }
        }
        return materials;
    }

    /**
     * 计算道路总费用。
     * 总费用 = 模板基础价格(amount × length) + 材料费用（如果开启材料模式）
     *
     * @param template 道路模板
     * @param length 拉伸长度
     * @param shopItems 商店物品映射（用于材料计价）
     * @return 总费用
     */
    public static double calculateCost(RoadTemplate template, int length, Map<String, com.sim.u.kraft.shop.ShopItem> shopItems) {
        double baseCost = calculateBaseCost(template, length);
        double materialCost = calculateMaterialCost(template, length, shopItems);
        return baseCost + materialCost;
    }

    /**
     * 计算模板基础价格（amount × length，amount <= 0 则为 0）
     */
    public static double calculateBaseCost(RoadTemplate template, int length) {
        if (template.amount() > 0) {
            return template.amount() * length;
        }
        return 0;
    }

    /**
     * 计算材料费用（仅在 enableMaterial 开启时计算，否则返回 0）
     */
    public static double calculateMaterialCost(RoadTemplate template, int length, Map<String, com.sim.u.kraft.shop.ShopItem> shopItems) {
        if (!com.sim.u.kraft.extra.Config.ENABLE_ROAD_MATERIAL.get()) {
            return 0;
        }
        double total = 0;
        Map<net.minecraft.world.item.Item, Integer> materials = calculateItemMaterials(template, length);
        for (Map.Entry<net.minecraft.world.item.Item, Integer> entry : materials.entrySet()) {
            String itemKey = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(entry.getKey()).toString();
            com.sim.u.kraft.shop.ShopItem shopItem = shopItems.get(itemKey);
            if (shopItem != null && shopItem.buyPrice() > 0) {
                total += shopItem.buyPrice() * entry.getValue();
            }
        }
        return total;
    }
}
