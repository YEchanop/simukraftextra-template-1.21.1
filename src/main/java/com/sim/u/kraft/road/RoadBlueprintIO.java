package com.sim.u.kraft.road;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.sim.u.kraft.extra.SimUKraftExtra;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * 道路蓝图导出/导入工具。
 * 将模板及其关联的 NBT 结构文件打包为 .zip 文件，便于社区分享。
 * .zip 内部结构：
 *   blueprint.json  - 模板元数据（包含 version、format 等信息）
 *   template.json   - 原始模板 JSON
 *   *.nbt           - 关联的 NBT 结构文件（如有）
 */
public class RoadBlueprintIO {

    private static final Logger LOGGER = LoggerFactory.getLogger("SimUKraftExtra/RoadBlueprint");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int FORMAT_VERSION = 1;

    /**
     * 导出模板为 .zip 蓝图文件。
     *
     * @param template 要导出的模板
     * @param zipFile  目标 .zip 文件
     * @return 是否导出成功
     */
    public static boolean exportBlueprint(RoadTemplate template, File zipFile) {
        Path dir = getTemplateDir();
        String id = template.id();

        try (FileOutputStream fos = new FileOutputStream(zipFile);
             BufferedOutputStream bos = new BufferedOutputStream(fos);
             ZipOutputStream zos = new ZipOutputStream(bos)) {

            // 1. 写入 blueprint.json（蓝图元信息）
            JsonObject blueprint = new JsonObject();
            blueprint.addProperty("format", FORMAT_VERSION);
            blueprint.addProperty("modId", SimUKraftExtra.MODID);
            blueprint.addProperty("templateId", id);
            blueprint.addProperty("exportTime", System.currentTimeMillis());
            zos.putNextEntry(new ZipEntry("blueprint.json"));
            zos.write(GSON.toJson(blueprint).getBytes("UTF-8"));
            zos.closeEntry();

            // 2. 写入 template.json（原始模板 JSON）
            File jsonFile = dir.resolve(id + ".json").toFile();
            if (jsonFile.exists()) {
                zos.putNextEntry(new ZipEntry("template.json"));
                zos.write(Files.readAllBytes(jsonFile.toPath()));
                zos.closeEntry();
            } else {
                // 如果外部 JSON 不存在，从模板对象生成
                zos.putNextEntry(new ZipEntry("template.json"));
                zos.write(generateTemplateJson(template).getBytes("UTF-8"));
                zos.closeEntry();
            }

            // 3. 写入关联的 NBT 结构文件
            String structureFile = template.structureFile();
            if (structureFile != null && !structureFile.isEmpty()) {
                File nbtFile = dir.resolve(structureFile).toFile();
                if (nbtFile.exists()) {
                    zos.putNextEntry(new ZipEntry(structureFile));
                    zos.write(Files.readAllBytes(nbtFile.toPath()));
                    zos.closeEntry();
                }
            }

            // 4. 检查同名 .nbt 文件（id.nbt）
            File sameNameNbt = dir.resolve(id + ".nbt").toFile();
            if (sameNameNbt.exists()) {
                zos.putNextEntry(new ZipEntry(id + ".nbt"));
                zos.write(Files.readAllBytes(sameNameNbt.toPath()));
                zos.closeEntry();
            }

            LOGGER.info("蓝图导出成功: {} -> {}", id, zipFile.getName());
            return true;

        } catch (IOException e) {
            LOGGER.error("蓝图导出失败: {}", id, e);
            return false;
        }
    }

    /**
     * 批量导出多个模板为单个 .zip 蓝图文件。
     * zip 内部结构：
     *   blueprint.json       - 蓝图元信息（包含所有模板ID列表）
     *   templates/<id>.json  - 每个模板的原始 JSON
     *   templates/<id>.nbt   - 每个模板关联的 NBT 结构文件（如有）
     *
     * @param templates 要导出的模板列表
     * @param zipFile   目标 .zip 文件
     * @return 是否导出成功
     */
    public static boolean exportMultiple(java.util.List<RoadTemplate> templates, File zipFile) {
        Path dir = getTemplateDir();

        try (FileOutputStream fos = new FileOutputStream(zipFile);
             BufferedOutputStream bos = new BufferedOutputStream(fos);
             ZipOutputStream zos = new ZipOutputStream(bos)) {

            // 1. 写入 blueprint.json
            JsonObject blueprint = new JsonObject();
            blueprint.addProperty("format", FORMAT_VERSION);
            blueprint.addProperty("modId", SimUKraftExtra.MODID);
            blueprint.addProperty("exportTime", System.currentTimeMillis());
            JsonArray templateIds = new JsonArray();
            for (RoadTemplate t : templates) {
                templateIds.add(t.id());
            }
            blueprint.add("templateIds", templateIds);
            blueprint.addProperty("batchExport", true);
            zos.putNextEntry(new ZipEntry("blueprint.json"));
            zos.write(GSON.toJson(blueprint).getBytes("UTF-8"));
            zos.closeEntry();

            // 2. 为每个模板写入文件
            int exported = 0;
            for (RoadTemplate template : templates) {
                String id = template.id();
                try {
                    // 写入 templates/<id>.json
                    File jsonFile = dir.resolve(id + ".json").toFile();
                    String jsonContent;
                    if (jsonFile.exists()) {
                        jsonContent = Files.readString(jsonFile.toPath());
                    } else {
                        jsonContent = generateTemplateJson(template);
                    }
                    zos.putNextEntry(new ZipEntry("templates/" + id + ".json"));
                    zos.write(jsonContent.getBytes("UTF-8"));
                    zos.closeEntry();

                    // 写入关联的 NBT 结构文件
                    String structureFile = template.structureFile();
                    if (structureFile != null && !structureFile.isEmpty()) {
                        File nbtFile = dir.resolve(structureFile).toFile();
                        if (nbtFile.exists()) {
                            zos.putNextEntry(new ZipEntry("templates/" + structureFile));
                            zos.write(Files.readAllBytes(nbtFile.toPath()));
                            zos.closeEntry();
                        }
                    }

                    // 检查同名 .nbt 文件
                    File sameNameNbt = dir.resolve(id + ".nbt").toFile();
                    if (sameNameNbt.exists()) {
                        zos.putNextEntry(new ZipEntry("templates/" + id + ".nbt"));
                        zos.write(Files.readAllBytes(sameNameNbt.toPath()));
                        zos.closeEntry();
                    }

                    exported++;
                } catch (Exception e) {
                    LOGGER.warn("批量导出时跳过模板 {}: {}", id, e.getMessage());
                }
            }

            LOGGER.info("批量蓝图导出成功: {} 个模板 -> {}", exported, zipFile.getName());
            return exported > 0;

        } catch (IOException e) {
            LOGGER.error("批量蓝图导出失败", e);
            return false;
        }
    }

    /**
     * 从 .zip 蓝图文件导入模板。
     *
     * @param zipFile 源 .zip 文件
     * @return 导入的模板ID，失败返回 null
     */
    public static String importBlueprint(File zipFile) {
        Path dir = getTemplateDir();

        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFile))) {
            String templateId = null;
            boolean hasBlueprint = false;
            boolean hasTemplate = false;

            // 第一遍：验证蓝图格式并获取模板ID
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                String name = entry.getName();
                if ("blueprint.json".equals(name)) {
                    hasBlueprint = true;
                    String content = new String(zis.readAllBytes(), "UTF-8");
                    JsonObject bp = GSON.fromJson(content, JsonObject.class);
                    if (bp.has("templateId")) {
                        templateId = bp.get("templateId").getAsString();
                    }
                    int format = bp.has("format") ? bp.get("format").getAsInt() : 0;
                    if (format > FORMAT_VERSION) {
                        LOGGER.warn("蓝图格式版本 {} 高于当前支持版本 {}，可能不兼容", format, FORMAT_VERSION);
                    }
                }
                if ("template.json".equals(name)) {
                    hasTemplate = true;
                }
                zis.closeEntry();
            }

            if (!hasBlueprint || !hasTemplate || templateId == null || templateId.isEmpty()) {
                LOGGER.error("无效的蓝图文件: 缺少 blueprint.json 或 template.json");
                return null;
            }

            // 检查模板ID合法性（只允许字母数字下划线）
            if (!templateId.matches("[a-zA-Z0-9_]+")) {
                LOGGER.error("无效的模板ID: {}", templateId);
                return null;
            }

            // 第二遍：解压文件到模板目录
            try (ZipInputStream zis2 = new ZipInputStream(new FileInputStream(zipFile))) {
                while ((entry = zis2.getNextEntry()) != null) {
                    String name = entry.getName();

                    // 安全检查：防止路径遍历攻击
                    if (name.contains("..") || name.startsWith("/") || name.startsWith("\\")) {
                        LOGGER.warn("跳过可疑路径: {}", name);
                        zis2.closeEntry();
                        continue;
                    }

                    // 只解压允许的文件类型
                    if (name.equals("blueprint.json")) {
                        zis2.closeEntry();
                        continue; // 蓝图元信息不需要保存
                    }

                    Path targetPath = dir.resolve(name);

                    // 确保目标路径在模板目录内（安全检查）
                    if (!targetPath.normalize().startsWith(dir.normalize())) {
                        LOGGER.warn("跳过路径遍历攻击: {}", name);
                        zis2.closeEntry();
                        continue;
                    }

                    // 创建父目录
                    Files.createDirectories(targetPath.getParent());

                    // 写入文件
                    Files.copy(zis2, targetPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    zis2.closeEntry();

                    LOGGER.info("解压蓝图文件: {}", name);
                }
            }

            LOGGER.info("蓝图导入成功: {} <- {}", templateId, zipFile.getName());
            return templateId;

        } catch (IOException e) {
            LOGGER.error("蓝图导入失败: {}", zipFile.getName(), e);
            return null;
        }
    }

    /**
     * 从模板对象生成 JSON 字符串（当外部 JSON 文件不存在时使用）。
     */
    private static String generateTemplateJson(RoadTemplate t) {
        JsonObject obj = new JsonObject();
        obj.addProperty("id", t.id());
        obj.addProperty("category", t.category());
        obj.addProperty("displayName", t.displayName());
        if (t.author() != null && !t.author().isEmpty()) {
            obj.addProperty("author", t.author());
        }
        if (t.description() != null && !t.description().isEmpty()) {
            obj.addProperty("description", t.description());
        }
        obj.addProperty("version", t.version());
        if (t.amount() > 0) {
            obj.addProperty("amount", t.amount());
        }
        obj.addProperty("size", t.width() + " x " + t.height() + " x " + t.length());
        if (t.structureFile() != null && !t.structureFile().isEmpty()) {
            obj.addProperty("structure", t.structureFile());
        }
        return GSON.toJson(obj);
    }

    /**
     * 将 .zip 蓝图文件解压到临时目录，返回文件名→File的映射。
     * 用于 RoadTemplateManager 直接从 .zip 加载模板，无需导入到模板目录。
     *
     * @param zipFile 源 .zip 文件
     * @return 文件名→临时文件的映射（如 "template.json" → File, "xxx.nbt" → File）
     */
    public static Map<String, File> extractToTemp(File zipFile) throws IOException {
        Map<String, File> result = new HashMap<>();

        // 创建临时目录
        Path tempDir = Files.createTempDirectory("simukraftextra_blueprint_");

        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(zipFile))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                String name = entry.getName();

                // 安全检查
                if (name.contains("..") || name.startsWith("/") || name.startsWith("\\")) {
                    zis.closeEntry();
                    continue;
                }

                // 跳过 blueprint.json（元信息不需要）
                if ("blueprint.json".equals(name)) {
                    zis.closeEntry();
                    continue;
                }

                // 只处理 .json 和 .nbt 文件
                if (!name.endsWith(".json") && !name.endsWith(".nbt")) {
                    zis.closeEntry();
                    continue;
                }

                // 提取文件名（去掉路径前缀）
                String fileName = new File(name).getName();
                Path targetPath = tempDir.resolve(fileName);

                // 安全检查：目标路径必须在临时目录内
                if (!targetPath.normalize().startsWith(tempDir.normalize())) {
                    zis.closeEntry();
                    continue;
                }

                Files.copy(zis, targetPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                zis.closeEntry();

                result.put(fileName, targetPath.toFile());
            }
        }

        return result;
    }

    private static Path getTemplateDir() {
        return Path.of("config", "simukraftextra", "road_templates");
    }
}
