package com.sim.u.kraft.economy.market;

import com.sim.u.kraft.extra.SimUKraftExtra;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.*;

public class MarketBlacklistConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String CONFIG_DIR = "./config/simukraftextra/";
    private static final String CONFIG_FILE = CONFIG_DIR + "market_blacklist.json";

    @SerializedName("rules")
    private List<Rule> rules = new ArrayList<>();

    private static MarketBlacklistConfig instance;

    private MarketBlacklistConfig() {}

    public static synchronized MarketBlacklistConfig getInstance() {
        if (instance == null) {
            load();
        }
        return instance;
    }

    public static void load() {
        File file = new File(CONFIG_FILE);
        if (file.exists()) {
            try (FileReader reader = new FileReader(file)) {
                instance = GSON.fromJson(reader, MarketBlacklistConfig.class);
                if (instance == null) {
                    instance = createDefault();
                } else {
                    if (instance.rules == null) {
                        instance.rules = new ArrayList<>();
                    }
                    for (Rule rule : instance.rules) {
                        if (rule.items == null) {
                            rule.items = new ArrayList<>();
                        }
                    }
                }
            } catch (IOException e) {
                SimUKraftExtra.LOGGER.error("Failed to load market blacklist config: {}", e.getMessage());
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
            SimUKraftExtra.LOGGER.error("Failed to save market blacklist config: {}", e.getMessage());
        }
    }

    private static MarketBlacklistConfig createDefault() {
        MarketBlacklistConfig config = new MarketBlacklistConfig();
        config.rules = new ArrayList<>();
        return config;
    }

    public List<Rule> getRules() {
        return Collections.unmodifiableList(rules);
    }

    public void addRule(Rule rule) {
        rules.add(rule);
        save();
    }

    public void removeRule(int index) {
        rules.remove(index);
        save();
    }

    public boolean isItemRestricted(Item item) {
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
        return isItemRestricted(itemId.toString());
    }

    public boolean isItemRestricted(String itemKey) {
        boolean isRestricted = false;

        for (Rule rule : rules) {
            if (!rule.enabled) {
                continue;
            }

            if ("whitelist".equalsIgnoreCase(rule.type)) {
                if (rule.items.contains(itemKey)) {
                    return false;
                }
            } else if ("blacklist".equalsIgnoreCase(rule.type)) {
                if (rule.items.contains(itemKey)) {
                    isRestricted = true;
                }
            }
        }

        return isRestricted;
    }

    public static class Rule {
        @SerializedName("enabled")
        private boolean enabled = true;

        @SerializedName("type")
        private String type = "blacklist";

        @SerializedName("items")
        private List<String> items = new ArrayList<>();

        public Rule() {}

        public Rule(boolean enabled, String type, List<String> items) {
            this.enabled = enabled;
            this.type = type;
            this.items = items != null ? items : new ArrayList<>();
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public List<String> getItems() {
            return Collections.unmodifiableList(items);
        }

        public void setItems(List<String> items) {
            this.items = items != null ? items : new ArrayList<>();
        }

        public void addItem(String item) {
            if (!items.contains(item)) {
                items.add(item);
            }
        }

        public void removeItem(String item) {
            items.remove(item);
        }
    }
}