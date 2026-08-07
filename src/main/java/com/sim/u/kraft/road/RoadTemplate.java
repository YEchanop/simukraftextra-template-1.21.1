package com.sim.u.kraft.road;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.block.state.BlockState;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 道路截面模板。
 * 支持三种数据来源：
 * 1. layers 密集网格格式：layers[y][x]，y从下到上，x从左到右
 * 2. blocks 稀疏列表格式：每个方块带独立的 (x, y, z) 相对坐标
 * 3. structure NBT 结构文件：从 .nbt 结构文件读取方块（外部目录加载时使用）
 */
public record RoadTemplate(
    String id,           // 模板唯一ID
    String category,     // 分类
    String displayName,  // 显示名称
    String author,       // 作者
    String description,   // 描述（模板说明文字）
    int version,         // 模板版本号（用于检测更新）
    double amount,       // 模板固定价格（<=0表示按材料自动计算）
    int width,           // 截面宽度（格，X方向）
    int height,          // 截面高度（格，Y方向）
    int length,          // 截面长度（格，Z方向）
    BlockPos originOffset,  // 原点偏移（相对于截面左下角的基准点）
    List<List<BlockState>> layers,  // 密集网格格式（layers[y][x]）
    List<TemplateBlock> blocks,      // 稀疏列表格式（每个方块带独立坐标）
    String structureFile             // NBT 结构文件名（相对于模板目录），null 表示不使用
) {
    public record TemplateBlock(int x, int y, int z, int period, BlockState state) {
        public TemplateBlock(int x, int y, int z, BlockState state) {
            this(x, y, z, 1, state);
        }
    }

    public RoadTemplate {
        if (author == null) author = "";
        if (description == null) description = "";
        if (version <= 0) version = 1;
        if (amount < 0) amount = 0;
        if (length <= 0) length = 1;
        if (originOffset == null) originOffset = BlockPos.ZERO;
        if (layers == null) layers = List.of();
        if (blocks == null) blocks = List.of();
    }

    public RoadTemplate(String id, String category, String displayName, int width, int height,
                        List<List<BlockState>> layers) {
        this(id, category, displayName, "", "", 1, 0, width, height, 1, BlockPos.ZERO, layers, List.of(), null);
    }

    public RoadTemplate(String id, String category, String displayName, String author, int width, int height,
                        List<List<BlockState>> layers) {
        this(id, category, displayName, author, "", 1, 0, width, height, 1, BlockPos.ZERO, layers, List.of(), null);
    }

    /**
     * 获取截面中所有方块的展开列表（合并 layers、blocks 和 NBT 结构）
     */
    public List<TemplateBlock> getAllBlocks() {
        List<TemplateBlock> result = new ArrayList<>();
        // 从 layers 展开
        for (int y = 0; y < layers.size(); y++) {
            List<BlockState> layer = layers.get(y);
            for (int x = 0; x < layer.size(); x++) {
                BlockState state = layer.get(x);
                if (!state.isAir()) {
                    result.add(new TemplateBlock(x, y, 0, state));
                }
            }
        }
        // 添加 blocks（稀疏列表）
        result.addAll(blocks);
        return result;
    }

    /**
     * 从 NBT 结构文件加载方块数据
     * @param nbtFile NBT 文件
     * @return 模板方块列表
     */
    public static List<TemplateBlock> loadBlocksFromNbt(File nbtFile) throws IOException {
        List<TemplateBlock> result = new ArrayList<>();
        CompoundTag root = NbtIo.read(nbtFile.toPath());
        if (root == null) return result;

        // 读取结构尺寸
        int[] size = root.getIntArray("size");
        if (size.length < 3) return result;
        int _width = size[0];
        int _height = size[1];
        int _length = size[2];

        // 读取方块列表
        var blocksTag = root.getList("blocks", 10);
        var paletteTag = root.getList("palette", 10);

        // 构建方块状态调色板
        BlockState[] palette = new BlockState[paletteTag.size()];
        for (int i = 0; i < paletteTag.size(); i++) {
            CompoundTag stateTag = paletteTag.getCompound(i);
            String blockName = stateTag.getString("Name");
            net.minecraft.resources.ResourceLocation rl = net.minecraft.resources.ResourceLocation.parse(blockName);
            net.minecraft.world.level.block.Block block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(rl)
                    .orElse(net.minecraft.world.level.block.Blocks.AIR);
            palette[i] = block.defaultBlockState();
        }

        // 读取方块
        for (int i = 0; i < blocksTag.size(); i++) {
            CompoundTag blockTag = blocksTag.getCompound(i);
            int[] pos = blockTag.getIntArray("pos");
            int stateIdx = blockTag.getInt("state");
            if (pos.length < 3 || stateIdx < 0 || stateIdx >= palette.length) continue;

            BlockState state = palette[stateIdx];
            if (!state.isAir()) {
                result.add(new TemplateBlock(pos[0], pos[1], pos[2], state));
            }
        }

        return result;
    }

    /**
     * 从 NBT 结构文件读取尺寸
     */
    public static int[] getNbtSize(File nbtFile) throws IOException {
        CompoundTag root = NbtIo.read(nbtFile.toPath());
        if (root == null) return new int[]{1, 1, 1};
        int[] size = root.getIntArray("size");
        if (size.length < 3) return new int[]{1, 1, 1};
        return size;
    }

    /**
     * 计算拉伸指定长度后的总材料需求（支持period周期方块）
     */
    public java.util.Map<BlockState, Integer> calculateMaterials(int length) {
        java.util.Map<BlockState, Integer> materials = new java.util.HashMap<>();
        for (TemplateBlock tb : getAllBlocks()) {
            if (!tb.state().isAir()) {
                int count;
                if (tb.period() > 1) {
                    count = Math.max(0, (length - tb.z() + tb.period() - 1) / tb.period());
                } else {
                    count = length;
                }
                if (count > 0) {
                    materials.merge(tb.state(), count, Integer::sum);
                }
            }
        }
        return materials;
    }
}
