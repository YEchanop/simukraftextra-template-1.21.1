package com.sim.u.kraft.road;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.sim.u.kraft.extra.SimUKraftExtra;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 道路模板收藏管理。
 * 收藏数据保存在 config/simukraftextra/road_favorites.json
 */
public class RoadFavorites {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Set<String> FAVORITES = new LinkedHashSet<>();
    private static Path savePath;

    public static void init(Path configDir) {
        savePath = configDir.resolve(SimUKraftExtra.MODID).resolve("road_favorites.json");
        load();
    }

    private static Path getSavePath() {
        if (savePath == null) {
            savePath = Path.of("config", "simukraftextra", "road_favorites.json");
        }
        return savePath;
    }

    public static synchronized void load() {
        FAVORITES.clear();
        File file = getSavePath().toFile();
        if (!file.exists()) return;

        try (FileReader r = new FileReader(file, java.nio.charset.StandardCharsets.UTF_8)) {
            String[] arr = GSON.fromJson(r, String[].class);
            if (arr != null) {
                Collections.addAll(FAVORITES, arr);
            }
        } catch (IOException e) {
            SimUKraftExtra.LOGGER.warn("[RoadFavorites] 加载收藏失败: {}", e.getMessage());
        }
    }

    public static synchronized void save() {
        File file = getSavePath().toFile();
        try {
            Path parent = file.toPath().getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }
            try (FileWriter w = new FileWriter(file, java.nio.charset.StandardCharsets.UTF_8)) {
                GSON.toJson(FAVORITES.toArray(new String[0]), w);
            }
        } catch (IOException e) {
            SimUKraftExtra.LOGGER.warn("[RoadFavorites] 保存收藏失败: {}", e.getMessage());
        }
    }

    public static synchronized boolean isFavorite(String templateId) {
        return FAVORITES.contains(templateId);
    }

    public static synchronized void toggle(String templateId) {
        if (FAVORITES.contains(templateId)) {
            FAVORITES.remove(templateId);
        } else {
            FAVORITES.add(templateId);
        }
        save();
    }

    public static synchronized Set<String> getAll() {
        return new LinkedHashSet<>(FAVORITES);
    }
}
