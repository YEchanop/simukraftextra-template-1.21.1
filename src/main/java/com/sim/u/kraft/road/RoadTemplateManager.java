package com.sim.u.kraft.road;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 道路模板管理器。
 * 所有模板完全从外部目录加载：config/simukraftextra/road_templates/
 * 支持两种文件：
 *   .json - 模板元数据（作者、分类、显示名等），可包含 layers/blocks 或引用 structure .nbt
 *   .nbt  - Minecraft 结构文件，作为模板的方块数据
 *
 * 首次运行时会从 jar 资源中导出预设模板到外部目录。
 * 每次加载时检测预设模板版本，若内置版本高于外部版本则自动更新。
 */
public class RoadTemplateManager {

    private static final Map<String, RoadTemplate> TEMPLATES = new LinkedHashMap<>();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final String[] PRESET_IDS = {
        "gravel_path", "dirt_path", "plank_path",
        "two_lane_road", "two_lane_road_green",
        "four_lane_road", "four_lane_road_green",
        "two_lane_highway", "three_lane_highway",
        "sidewalk", "sidewalk_lit",
        "wood_bridge_2lane", "stone_bridge_4lane",
        "intersection_cross_3lane", "intersection_cross_5lane",
        "intersection_turn_left", "intersection_turn_right",
        "intersection_roundabout",
        "test_large_building"
    };

    private static Path templateDir;

    public static void init(Path configDir) {
        templateDir = configDir.resolve(SimUKraftExtra.MODID).resolve("road_templates");
        loadAll();
    }

    /**
     * 重新加载所有模板（导入蓝图后调用）
     */
    public static void reload() {
        loadAll();
    }

    private static Path getTemplateDir() {
        if (templateDir == null) {
            templateDir = Path.of("config", "simukraftextra", "road_templates");
        }
        return templateDir;
    }

    /**
     * 加载所有模板：首次运行时导出预设，检测版本更新，然后扫描外部目录
     */
    public static synchronized void loadAll() {
        TEMPLATES.clear();

        Path dir = getTemplateDir();
        try {
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }
        } catch (IOException e) {
            SimUKraftExtra.LOGGER.error("[RoadTemplate] 无法创建模板目录: {}", e.getMessage());
            return;
        }

        // 首次运行：检测到 gravel_path.json 不存在时导出预设
        Path marker = dir.resolve("gravel_path.json");
        if (!Files.exists(marker)) {
            SimUKraftExtra.LOGGER.info("[RoadTemplate] 首次运行，导出预设模板到 {}", dir);
            exportPresets(dir);
        } else {
            // 非首次运行：检测预设模板版本更新
            checkAndUpdatePresets(dir);
        }

        // 扫描目录
        File[] files = dir.toFile().listFiles();
        if (files == null || files.length == 0) {
            SimUKraftExtra.LOGGER.warn("[RoadTemplate] 模板目录为空: {}", dir);
            return;
        }

        // 收集所有 json、nbt 和 zip 文件
        Map<String, File> jsonFiles = new HashMap<>();
        Map<String, File> nbtFiles = new HashMap<>();
        List<File> zipFiles = new ArrayList<>();

        for (File f : files) {
            String name = f.getName();
            if (name.endsWith(".json")) {
                String id = name.substring(0, name.length() - 5);
                jsonFiles.put(id, f);
            } else if (name.endsWith(".nbt")) {
                String id = name.substring(0, name.length() - 4);
                nbtFiles.put(id, f);
            } else if (name.endsWith(".zip")) {
                zipFiles.add(f);
            }
        }

        // 处理 .zip 蓝图文件：解压到临时目录后加载
        for (File zipFile : zipFiles) {
            try {
                Map<String, File> extracted = RoadBlueprintIO.extractToTemp(zipFile);
                if (extracted.containsKey("template.json")) {
                    File templateJson = extracted.get("template.json");
                    // 从 template.json 读取模板ID
                    String zipId = readTemplateIdFromJson(templateJson);
                    if (zipId != null && !zipId.isEmpty() && zipId.matches("[a-zA-Z0-9_]+")) {
                        // 如果同名的 json/nbt 已存在，跳过（本地文件优先）
                        if (!jsonFiles.containsKey(zipId)) {
                            jsonFiles.put(zipId, templateJson);
                            // 关联的 nbt 文件
                            File nbtFromZip = extracted.get(zipId + ".nbt");
                            if (nbtFromZip != null) {
                                nbtFiles.put(zipId, nbtFromZip);
                            }
                            // structure 指向的 nbt 文件
                            String structFile = readStructureFileFromJson(templateJson);
                            if (structFile != null && !structFile.isEmpty()) {
                                File structNbt = extracted.get(structFile);
                                if (structNbt != null) {
                                    // 将结构文件映射到模板ID下（loadTemplate 会通过 structureFile 字段处理）
                                    nbtFiles.put(zipId + "_struct", structNbt);
                                }
                            }
                            SimUKraftExtra.LOGGER.info("[RoadTemplate] 从 .zip 加载模板: {} ({})", zipId, zipFile.getName());
                        } else {
                            SimUKraftExtra.LOGGER.info("[RoadTemplate] 跳过 .zip 模板 {}（本地已存在）", zipId);
                        }
                    }
                }
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.warn("[RoadTemplate] 加载 .zip 蓝图 {} 失败: {}", zipFile.getName(), e.getMessage());
            }
        }

        // 处理所有模板
        Set<String> allIds = new LinkedHashSet<>(jsonFiles.keySet());
        allIds.addAll(nbtFiles.keySet());

        for (String id : allIds) {
            try {
                RoadTemplate t = loadTemplate(id, jsonFiles.get(id), nbtFiles.get(id));
                if (t != null) {
                    TEMPLATES.put(t.id(), t);
                }
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.warn("[RoadTemplate] 加载模板 {} 失败: {}", id, e.getMessage());
            }
        }

        SimUKraftExtra.LOGGER.info("[RoadTemplate] 已加载 {} 个模板", TEMPLATES.size());
    }

    /**
     * 检测预设模板版本，若内置版本高于外部版本则自动覆盖更新
     */
    private static void checkAndUpdatePresets(Path dir) {
        int updated = 0;
        for (String id : PRESET_IDS) {
            try {
                int externalVersion = readExternalVersion(dir.resolve(id + ".json"));
                int builtinVersion = readBuiltinVersion(id);
                if (builtinVersion > externalVersion) {
                    SimUKraftExtra.LOGGER.info("[RoadTemplate] 模板 {} 需要更新: 外部v{} → 内置v{}, 正在更新...",
                            id, externalVersion, builtinVersion);
                    exportPreset(id, dir);
                    updated++;
                }
            } catch (Exception e) {
                // 读取版本失败时也更新（可能是旧格式没有version字段）
                SimUKraftExtra.LOGGER.info("[RoadTemplate] 模板 {} 版本检测失败，重新导出", id);
                exportPreset(id, dir);
                updated++;
            }
        }
        if (updated > 0) {
            SimUKraftExtra.LOGGER.info("[RoadTemplate] 已更新 {} 个预设模板", updated);
        }
    }

    /**
     * 读取外部JSON文件的version字段
     */
    /**
     * 从 JSON 文件读取模板ID
     */
    private static String readTemplateIdFromJson(File jsonFile) {
        try (Reader r = new FileReader(jsonFile, java.nio.charset.StandardCharsets.UTF_8)) {
            JsonObject obj = GSON.fromJson(r, JsonObject.class);
            if (obj != null && obj.has("id")) {
                return obj.get("id").getAsString();
            }
        } catch (Exception ignored) {}
        return null;
    }

    /**
     * 从 JSON 文件读取 structure 字段（NBT结构文件名）
     */
    private static String readStructureFileFromJson(File jsonFile) {
        try (Reader r = new FileReader(jsonFile, java.nio.charset.StandardCharsets.UTF_8)) {
            JsonObject obj = GSON.fromJson(r, JsonObject.class);
            if (obj != null && obj.has("structure")) {
                return obj.get("structure").getAsString();
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static int readExternalVersion(Path jsonPath) {
        if (!Files.exists(jsonPath)) return 0;
        try (Reader r = new FileReader(jsonPath.toFile(), java.nio.charset.StandardCharsets.UTF_8)) {
            JsonObject obj = GSON.fromJson(r, JsonObject.class);
            if (obj != null && obj.has("version")) {
                return obj.get("version").getAsInt();
            }
        } catch (Exception ignored) {}
        return 0; // 没有version字段视为版本0，需要更新
    }

    /**
     * 读取内置JAR资源中JSON的version字段
     */
    private static int readBuiltinVersion(String id) {
        String resourcePath = "/assets/simukraftextra/road_templates/" + id + ".json";
        try (InputStream is = RoadTemplateManager.class.getResourceAsStream(resourcePath)) {
            if (is == null) return 0;
            String content = new String(is.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            JsonObject obj = GSON.fromJson(content, JsonObject.class);
            if (obj != null && obj.has("version")) {
                return obj.get("version").getAsInt();
            }
        } catch (Exception ignored) {}
        return 1; // 内置资源没有version字段时默认为1（比旧的外部版本0高）
    }

    /**
     * 加载单个模板（支持纯 json、纯 nbt、json+nbt 组合）
     */
    private static RoadTemplate loadTemplate(String id, File jsonFile, File nbtFile) {
        String category = "custom";
        String displayName = id;
        String author = "";
        String description = "";
        int version = 1;
        double amount = 0;
        int width = 1;
        int height = 1;
        int length = 1;
        BlockPos originOffset = BlockPos.ZERO;
        List<List<BlockState>> layers = new ArrayList<>();
        List<RoadTemplate.TemplateBlock> blocks = new ArrayList<>();

        // 1. 先加载 NBT（如果存在）获取方块数据和尺寸
        if (nbtFile != null) {
            try {
                int[] size = RoadTemplate.getNbtSize(nbtFile);
                width = size[0];
                height = size[1];
                length = size.length >= 3 ? size[2] : 1;
                blocks = RoadTemplate.loadBlocksFromNbt(nbtFile);
            } catch (IOException e) {
                SimUKraftExtra.LOGGER.warn("[RoadTemplate] 读取 NBT {} 失败: {}", nbtFile.getName(), e.getMessage());
            }
        }

        // 2. 再加载 JSON 覆盖元数据（如果存在）
        if (jsonFile != null) {
            try (Reader r = new FileReader(jsonFile, java.nio.charset.StandardCharsets.UTF_8)) {
                JsonObject obj = GSON.fromJson(r, JsonObject.class);
                if (obj != null) {
                    // 基础字段
                    if (obj.has("id")) id = obj.get("id").getAsString();
                    if (obj.has("category")) category = obj.get("category").getAsString();
                    if (obj.has("displayName")) displayName = obj.get("displayName").getAsString();
                    if (obj.has("author")) author = obj.get("author").getAsString();
                    if (obj.has("description")) description = obj.get("description").getAsString();
                    if (obj.has("version")) version = obj.get("version").getAsInt();
                    if (obj.has("amount")) amount = obj.get("amount").getAsDouble();
                    if (obj.has("size")) {
                        String sizeStr = obj.get("size").getAsString().replace("×", "x").replace(" ", "");
                        String[] parts = sizeStr.split("x");
                        if (parts.length >= 3) {
                            try {
                                width = Integer.parseInt(parts[0].trim());
                                height = Integer.parseInt(parts[1].trim());
                                length = Integer.parseInt(parts[2].trim());
                            } catch (NumberFormatException ignored) {}
                        }
                    }
                    if (obj.has("width")) width = obj.get("width").getAsInt();
                    if (obj.has("height")) height = obj.get("height").getAsInt();
                    if (obj.has("length")) length = obj.get("length").getAsInt();
                    if (obj.has("originOffset")) {
                        JsonObject oo = obj.getAsJsonObject("originOffset");
                        originOffset = new BlockPos(
                            oo.has("x") ? oo.get("x").getAsInt() : 0,
                            oo.has("y") ? oo.get("y").getAsInt() : 0,
                            oo.has("z") ? oo.get("z").getAsInt() : 0
                        );
                    }

                    // 如果 JSON 中包含 layers/blocks，优先使用（覆盖 NBT）
                    boolean hasJsonData = false;
                    if (obj.has("layers")) {
                        hasJsonData = true;
                        layers = parseLayers(obj.getAsJsonArray("layers"));
                        blocks.clear();  // JSON 有 layers 就清空 NBT 的 blocks
                        // 从 layers 自动推断尺寸（如果未显式指定）
                        if (!obj.has("width") && !obj.has("size") && !layers.isEmpty()) {
                            width = layers.get(0).size();
                        }
                        if (!obj.has("height") && !obj.has("size") && !layers.isEmpty()) {
                            height = layers.size();
                        }
                    }
                    if (obj.has("blocks")) {
                        hasJsonData = true;
                        blocks = parseBlocks(obj.getAsJsonArray("blocks"));
                    }

                    // JSON 指定了 structure 但未提供 layers/blocks → 用 NBT 数据
                    if (!hasJsonData && obj.has("structure")) {
                        String structure = obj.get("structure").getAsString();
                        File structureFile = new File(jsonFile.getParentFile(), structure);
                        if (structureFile.exists()) {
                            try {
                                int[] nbtSize = RoadTemplate.getNbtSize(structureFile);
                                width = nbtSize[0];
                                height = nbtSize[1];
                                length = nbtSize.length >= 3 ? nbtSize[2] : 1;
                                blocks = RoadTemplate.loadBlocksFromNbt(structureFile);
                            } catch (IOException ignored) {}
                        }
                    }
                }
            } catch (Exception e) {
                SimUKraftExtra.LOGGER.warn("[RoadTemplate] 读取 JSON {} 失败: {}", jsonFile.getName(), e.getMessage());
            }
        }

        return new RoadTemplate(id, category, displayName, author, description, version, amount, width, height, length,
                originOffset, layers, blocks, nbtFile != null ? nbtFile.getName() : null);
    }

    private static List<List<BlockState>> parseLayers(JsonArray layersArray) {
        List<List<BlockState>> result = new ArrayList<>();
        for (JsonElement layerElem : layersArray) {
            List<BlockState> layer = new ArrayList<>();
            for (JsonElement blockElem : layerElem.getAsJsonArray()) {
                String blockId = blockElem.getAsString();
                layer.add(parseBlockState(blockId));
            }
            result.add(layer);
        }
        return result;
    }

    private static List<RoadTemplate.TemplateBlock> parseBlocks(JsonArray blocksArray) {
        List<RoadTemplate.TemplateBlock> result = new ArrayList<>();
        for (JsonElement elem : blocksArray) {
            JsonObject obj = elem.getAsJsonObject();
            int x = obj.has("x") ? obj.get("x").getAsInt() : 0;
            int y = obj.has("y") ? obj.get("y").getAsInt() : 0;
            int z = obj.has("z") ? obj.get("z").getAsInt() : 0;
            int period = obj.has("period") ? obj.get("period").getAsInt() : 1;
            String blockId = obj.get("block").getAsString();
            BlockState state = parseBlockState(blockId);
            if (!state.isAir()) {
                result.add(new RoadTemplate.TemplateBlock(x, y, z, period, state));
            }
        }
        return result;
    }

    private static BlockState parseBlockState(String blockId) {
        try {
            ResourceLocation rl = ResourceLocation.parse(blockId);
            Block block = BuiltInRegistries.BLOCK.getOptional(rl).orElse(Blocks.AIR);
            return block.defaultBlockState();
        } catch (Exception e) {
            return Blocks.AIR.defaultBlockState();
        }
    }

    // ===== 从资源导出预设模板 =====
    private static void exportPresets(Path dir) {
        for (String id : PRESET_IDS) {
            exportPreset(id, dir);
        }
    }

    private static void exportPreset(String id, Path dir) {
        String resourcePath = "/assets/simukraftextra/road_templates/" + id + ".json";
        try (InputStream is = RoadTemplateManager.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                SimUKraftExtra.LOGGER.warn("[RoadTemplate] 资源不存在，跳过导出: {}", resourcePath);
                return;
            }
            Path target = dir.resolve(id + ".json");
            Files.copy(is, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            SimUKraftExtra.LOGGER.warn("[RoadTemplate] 导出 {} 失败: {}", id, e.getMessage());
        }
    }

    // ===== 查询 API =====

    public static List<RoadTemplate> getAll() {
        return new ArrayList<>(TEMPLATES.values());
    }

    public static RoadTemplate get(String id) {
        return TEMPLATES.get(id);
    }

    public static List<RoadTemplate> getByCategory(String category) {
        List<RoadTemplate> result = new ArrayList<>();
        for (RoadTemplate t : TEMPLATES.values()) {
            if (t.category().equals(category)) {
                result.add(t);
            }
        }
        return result;
    }

    public static List<String> getCategories() {
        Set<String> cats = new LinkedHashSet<>();
        for (RoadTemplate t : TEMPLATES.values()) {
            cats.add(t.category());
        }
        return new ArrayList<>(cats);
    }

    /**
     * 获取模板目录路径
     */
    public static Path getTemplateDirPath() {
        return getTemplateDir();
    }

    /**
     * 保存模板 JSON 到外部文件（编辑器回写时使用）。
     * 版本号自动递增以防止被内置版本覆盖。
     *
     * @param template 要保存的模板
     */
    public static void saveTemplateJson(RoadTemplate template) {
        Path dir = getTemplateDir();
        try {
            Files.createDirectories(dir);

            JsonObject obj = new JsonObject();
            obj.addProperty("id", template.id());
            obj.addProperty("category", template.category());
            obj.addProperty("displayName", template.displayName());
            if (template.author() != null && !template.author().isEmpty()) {
                obj.addProperty("author", template.author());
            }
            if (template.description() != null && !template.description().isEmpty()) {
                obj.addProperty("description", template.description());
            }
            // 版本号+1，防止被内置版本覆盖
            obj.addProperty("version", template.version() + 1);
            if (template.amount() > 0) {
                obj.addProperty("amount", template.amount());
            }
            // 优先写入 size 字段
            obj.addProperty("size", template.width() + " x " + template.height() + " x " + template.length());
            if (template.structureFile() != null && !template.structureFile().isEmpty()) {
                obj.addProperty("structure", template.structureFile());
            }

            Path target = dir.resolve(template.id() + ".json");
            Files.writeString(target, GSON.toJson(obj));
            SimUKraftExtra.LOGGER.info("[RoadTemplate] 已保存模板: {} (v{})", template.id(), template.version() + 1);
        } catch (IOException e) {
            SimUKraftExtra.LOGGER.error("[RoadTemplate] 保存模板 {} 失败: {}", template.id(), e.getMessage());
        }
    }
}
