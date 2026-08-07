package com.sim.u.kraft.citizen_autofeed;

import com.sim.u.kraft.extra.SimUKraftExtra;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CitizenAutoFeedConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String CONFIG_DIR = "./config/simukraftextra/";
    private static final String CONFIG_FILE = CONFIG_DIR + "citizen_autofeed.json";

    private boolean enabled = true;
    private String shopName = "default";
    private List<String> foodItems = new ArrayList<>();
    private double hungerThreshold = 15.0;
    private double maxFoodCostPerCitizen = 5.0;

    private static CitizenAutoFeedConfig instance;

    private CitizenAutoFeedConfig() {}

    public static synchronized CitizenAutoFeedConfig getInstance() {
        if (instance == null) {
            load();
        }
        return instance;
    }

    public static void load() {
        File file = new File(CONFIG_FILE);
        if (file.exists()) {
            try (FileReader reader = new FileReader(file)) {
                instance = GSON.fromJson(reader, CitizenAutoFeedConfig.class);
                if (instance == null) {
                    instance = createDefault();
                } else {
                    if (instance.foodItems == null) {
                        instance.foodItems = createDefault().foodItems;
                    }
                }
            } catch (IOException e) {
                SimUKraftExtra.LOGGER.error("Failed to load citizen autofeed config: {}", e.getMessage());
                instance = createDefault();
            }
        } else {
            instance = createDefault();
            save();
        }
    }

    public static void save() {
        try {
            File dir = new File(CONFIG_DIR);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
                GSON.toJson(instance, writer);
            }
        } catch (IOException e) {
            SimUKraftExtra.LOGGER.error("Failed to save citizen autofeed config: {}", e.getMessage());
        }
    }

    private static CitizenAutoFeedConfig createDefault() {
        CitizenAutoFeedConfig config = new CitizenAutoFeedConfig();
        config.enabled = true;
        config.shopName = "default";
        config.foodItems = new ArrayList<>(List.of(
            "minecraft:bread",
            "minecraft:cooked_beef",
            "minecraft:cooked_porkchop",
            "minecraft:cooked_chicken",
            "minecraft:cooked_mutton",
            "minecraft:cooked_rabbit",
            "minecraft:cooked_cod",
            "minecraft:cooked_salmon",
            "minecraft:golden_carrot",
            "minecraft:apple",
            "minecraft:carrot",
            "minecraft:potato",
            "minecraft:baked_potato",
            "minecraft:beetroot",
            "minecraft:cookie"
        ));
        config.hungerThreshold = 15.0;
        config.maxFoodCostPerCitizen = 5.0;
        return config;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        save();
    }

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
        save();
    }

    public List<String> getFoodItems() {
        return Collections.unmodifiableList(foodItems);
    }

    public void setFoodItems(List<String> foodItems) {
        this.foodItems = foodItems != null ? foodItems : new ArrayList<>();
        save();
    }

    public double getHungerThreshold() {
        return hungerThreshold;
    }

    public void setHungerThreshold(double hungerThreshold) {
        this.hungerThreshold = hungerThreshold;
        save();
    }

    public double getMaxFoodCostPerCitizen() {
        return maxFoodCostPerCitizen;
    }

    public void setMaxFoodCostPerCitizen(double maxFoodCostPerCitizen) {
        this.maxFoodCostPerCitizen = maxFoodCostPerCitizen;
        save();
    }
}