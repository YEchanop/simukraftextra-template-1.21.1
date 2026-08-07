package com.sim.u.kraft.shop;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class ShopConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String SHOP_DIR_NAME = "shops";
    private static final String SHOP_FILE_EXT = ".json";

    private static Path getShopDirectory() {
        Path configDir = Paths.get("./config", SimUKraftExtra.MODID);
        Path shopDir = configDir.resolve(SHOP_DIR_NAME);
        try {
            if (!Files.exists(shopDir)) {
                Files.createDirectories(shopDir);
            }
        } catch (IOException e) {
            SimUKraftExtra.LOGGER.error("Failed to create shop directory: {}", e.getMessage());
        }
        return shopDir;
    }

    public static List<String> getShopNames() {
        List<String> names = new ArrayList<>();
        Path shopDir = getShopDirectory();
        try {
            if (Files.exists(shopDir)) {
                Files.list(shopDir)
                        .filter(Files::isRegularFile)
                        .filter(p -> p.toString().endsWith(SHOP_FILE_EXT))
                        .forEach(p -> {
                            String fileName = p.getFileName().toString();
                            names.add(fileName.substring(0, fileName.length() - SHOP_FILE_EXT.length()));
                        });
            }
        } catch (IOException e) {
            SimUKraftExtra.LOGGER.error("Failed to list shop files: {}", e.getMessage());
        }
        return names;
    }

    public static boolean shopExists(String shopName) {
        Path filePath = getShopDirectory().resolve(shopName + SHOP_FILE_EXT);
        return Files.exists(filePath);
    }

    public static List<ShopItem> loadShop(String shopName) {
        Path filePath = getShopDirectory().resolve(shopName + SHOP_FILE_EXT);
        if (!Files.exists(filePath)) {
            return new ArrayList<>();
        }

        try (Reader reader = Files.newBufferedReader(filePath)) {
            List<Map<String, Object>> rawItems = GSON.fromJson(reader, new TypeToken<List<Map<String, Object>>>() {}.getType());
            List<ShopItem> items = new ArrayList<>();
            if (rawItems != null) {
                for (Map<String, Object> rawItem : rawItems) {
                    try {
                        String itemKey = (String) rawItem.get("item");
                        double buyPrice = ((Number) rawItem.get("buyPrice")).doubleValue();
                        double sellPrice = ((Number) rawItem.get("sellPrice")).doubleValue();
                        double buyPricePerStack = rawItem.containsKey("buyPricePerStack") ? ((Number) rawItem.get("buyPricePerStack")).doubleValue() : buyPrice * 64;
                        double sellPricePerStack = rawItem.containsKey("sellPricePerStack") ? ((Number) rawItem.get("sellPricePerStack")).doubleValue() : sellPrice * 64;
                        int maxBuyQuantity = rawItem.containsKey("maxBuyQuantity") ? ((Number) rawItem.get("maxBuyQuantity")).intValue() : 64;
                        int maxSellQuantity = rawItem.containsKey("maxSellQuantity") ? ((Number) rawItem.get("maxSellQuantity")).intValue() : 64;
                        boolean unlimitedBuy = rawItem.containsKey("unlimitedBuy") && (Boolean) rawItem.get("unlimitedBuy");
                        boolean unlimitedSell = rawItem.containsKey("unlimitedSell") && (Boolean) rawItem.get("unlimitedSell");
                        String permissionStr = rawItem.containsKey("buyPermission") ? (String) rawItem.get("buyPermission") : "BOTH";
                        ShopItem.BuyPermission buyPermission;
                        try {
                            buyPermission = ShopItem.BuyPermission.valueOf(permissionStr.toUpperCase());
                        } catch (IllegalArgumentException e) {
                            buyPermission = ShopItem.BuyPermission.BOTH;
                        }

                        if (itemKey != null && buyPrice >= 0 && sellPrice >= 0 && getItemFromKey(itemKey) != null) {
                            items.add(new ShopItem(itemKey, buyPrice, sellPrice, buyPricePerStack, sellPricePerStack, maxBuyQuantity, maxSellQuantity, unlimitedBuy, unlimitedSell, buyPermission));
                        }
                    } catch (Exception e) {
                        SimUKraftExtra.LOGGER.warn("Failed to parse shop item: {}", e.getMessage());
                    }
                }
            }
            return items;
        } catch (IOException e) {
            SimUKraftExtra.LOGGER.error("Failed to load shop {}: {}", shopName, e.getMessage());
            return new ArrayList<>();
        }
    }

    public static boolean saveShop(String shopName, List<ShopItem> items) {
        if (shopName == null || shopName.isEmpty()) {
            return false;
        }

        try {
            List<Map<String, Object>> rawItems = new ArrayList<>();
            for (ShopItem item : items) {
                Map<String, Object> rawItem = new ConcurrentHashMap<>();
                rawItem.put("item", item.itemKey());
                rawItem.put("buyPrice", item.buyPrice());
                rawItem.put("sellPrice", item.sellPrice());
                rawItem.put("buyPricePerStack", item.buyPricePerStack());
                rawItem.put("sellPricePerStack", item.sellPricePerStack());
                rawItem.put("maxBuyQuantity", item.maxBuyQuantity());
                rawItem.put("maxSellQuantity", item.maxSellQuantity());
                rawItem.put("unlimitedBuy", item.unlimitedBuy());
                rawItem.put("unlimitedSell", item.unlimitedSell());
                rawItem.put("buyPermission", item.buyPermission().name());
                rawItems.add(rawItem);
            }

            Path filePath = getShopDirectory().resolve(shopName + SHOP_FILE_EXT);
            try (Writer writer = Files.newBufferedWriter(filePath)) {
                GSON.toJson(rawItems, writer);
            }

            SimUKraftExtra.LOGGER.info("Saved shop {} with {} items", shopName, items.size());
            return true;
        } catch (IOException e) {
            SimUKraftExtra.LOGGER.error("Failed to save shop {}: {}", shopName, e.getMessage());
            return false;
        }
    }

    public static boolean deleteShop(String shopName) {
        Path filePath = getShopDirectory().resolve(shopName + SHOP_FILE_EXT);
        try {
            boolean deleted = Files.deleteIfExists(filePath);
            if (deleted) {
                SimUKraftExtra.LOGGER.info("Deleted shop: {}", shopName);
            }
            return deleted;
        } catch (IOException e) {
            SimUKraftExtra.LOGGER.error("Failed to delete shop {}: {}", shopName, e.getMessage());
            return false;
        }
    }

    public static String getItemKey(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    public static Item getItemFromKey(String itemKey) {
        int colonIndex = itemKey.indexOf(':');
        String namespace = colonIndex >= 0 ? itemKey.substring(0, colonIndex) : "minecraft";
        String path = colonIndex >= 0 ? itemKey.substring(colonIndex + 1) : itemKey;
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(namespace, path)).orElse(null);
    }

    public static void createDefaultShop() {
        String defaultName = "default";
        boolean isNew = !shopExists(defaultName);

        List<ShopItem> defaultItems = isNew ? new ArrayList<>() : loadShop(defaultName);
        Set<String> existingKeys = new HashSet<>();
        for (ShopItem item : defaultItems) {
            existingKeys.add(item.itemKey());
        }

        if (isNew) {
            defaultItems.add(new ShopItem("minecraft:apple", 0.05, 0.03, 0.05 * 64, 0.03 * 64, 64, 64, true, true, ShopItem.BuyPermission.CITIZEN_ONLY));
            defaultItems.add(new ShopItem("minecraft:carrot", 0.02, 0.01, 0.02 * 64, 0.01 * 64, 64, 64, true, true, ShopItem.BuyPermission.CITIZEN_ONLY));
            defaultItems.add(new ShopItem("minecraft:potato", 0.02, 0.01, 0.02 * 64, 0.01 * 64, 64, 64, true, true, ShopItem.BuyPermission.CITIZEN_ONLY));
            defaultItems.add(new ShopItem("minecraft:golden_carrot", 0.2, 0.12, 0.2 * 64, 0.12 * 64, 64, 64, true, true, ShopItem.BuyPermission.CITIZEN_ONLY));
            defaultItems.add(new ShopItem("minecraft:cooked_fish", 0.1, 0.06, 0.1 * 64, 0.06 * 64, 64, 64, true, true, ShopItem.BuyPermission.CITIZEN_ONLY));
            defaultItems.add(new ShopItem("minecraft:cooked_chicken", 0.1, 0.06, 0.1 * 64, 0.06 * 64, 64, 64, true, true, ShopItem.BuyPermission.CITIZEN_ONLY));
            for (ShopItem item : defaultItems) {
                existingKeys.add(item.itemKey());
            }
        }

        // 根据主模组材料分类组（组名|headers|members），只上架headers（顶级材料）
        // members（衍生方块：slab, stairs, wall, fence_gate, glass_pane等）可以被headers替代，不需要单独上架
        java.util.Set<String> MEMBERS_TO_SKIP = new java.util.HashSet<>(java.util.List.of(
            // planks_family：所有木楼梯、木台阶可以被木板替代
            "oak_slab", "spruce_slab", "birch_slab", "jungle_slab", "acacia_slab", "dark_oak_slab",
            "mangrove_slab", "cherry_slab", "bamboo_slab", "crimson_slab", "warped_slab",
            "oak_stairs", "spruce_stairs", "birch_stairs", "jungle_stairs", "acacia_stairs", "dark_oak_stairs",
            "mangrove_stairs", "cherry_stairs", "bamboo_stairs", "crimson_stairs", "warped_stairs",
            // stone_family：石质楼梯、台阶、墙体可以被原石等替代
            "stone_slab", "stone_stairs",
            "andesite_slab", "andesite_stairs", "andesite_wall",
            "granite_slab", "granite_stairs", "granite_wall",
            "diorite_slab", "diorite_stairs", "diorite_wall",
            "polished_andesite_slab", "polished_andesite_stairs",
            "polished_granite_slab", "polished_granite_stairs",
            "polished_diorite_slab", "polished_diorite_stairs",
            "polished_andesite_wall", "polished_granite_wall", "polished_diorite_wall",
            // cobblestone_family：圆石楼梯、台阶、墙体
            "cobblestone_slab", "cobblestone_stairs", "cobblestone_wall",
            "mossy_cobblestone_slab", "mossy_cobblestone_stairs", "mossy_cobblestone_wall",
            // stone_bricks：石砖楼梯、台阶、墙体
            "stone_brick_slab", "stone_brick_stairs", "stone_brick_wall",
            "mossy_stone_brick_slab", "mossy_stone_brick_stairs", "mossy_stone_brick_wall",
            // deepslate_family：深板岩楼梯、台阶、墙体
            "cobbled_deepslate_slab", "cobbled_deepslate_stairs", "cobbled_deepslate_wall",
            "polished_deepslate_slab", "polished_deepslate_stairs", "polished_deepslate_wall",
            "deepslate_brick_slab", "deepslate_brick_stairs", "deepslate_brick_wall",
            "deepslate_tile_slab", "deepslate_tile_stairs", "deepslate_tile_wall",
            // black_stone_family：黑石楼梯、台阶、墙体
            "blackstone_slab", "blackstone_stairs", "blackstone_wall",
            "polished_blackstone_slab", "polished_blackstone_stairs", "polished_blackstone_wall",
            "polished_blackstone_brick_slab", "polished_blackstone_brick_stairs", "polished_blackstone_brick_wall",
            // bricks：砖块楼梯、台阶、墙体
            "brick_slab", "brick_stairs", "brick_wall",
            // packed：泥砖楼梯、台阶、墙体
            "mud_brick_slab", "mud_brick_stairs", "mud_brick_wall",
            // sandstone：砂岩楼梯、台阶、墙体
            "sandstone_slab", "cut_sandstone_slab", "smooth_sandstone_slab",
            "sandstone_stairs", "smooth_sandstone_stairs",
            "sandstone_wall",
            // red_sandstone：红砂岩楼梯、台阶、墙体
            "red_sandstone_slab", "cut_red_sandstone_slab", "smooth_red_sandstone_slab",
            "red_sandstone_stairs", "smooth_red_sandstone_stairs",
            "red_sandstone_wall",
            // end_stone_bricks & purpur：末地石砖、紫颂块楼梯、台阶、墙体
            "end_stone_brick_stairs", "end_stone_brick_slab", "end_stone_brick_wall",
            "purpur_stairs", "purpur_slab",
            // tuff：凝灰岩楼梯、台阶、墙体
            "tuff_slab", "tuff_stairs", "tuff_wall",
            // quartz：石英楼梯、台阶
            "quartz_slab", "quartz_stairs",
            "quartz_brick_slab", "quartz_brick_stairs",
            "smooth_quartz_slab", "smooth_quartz_stairs",
            // nether bricks：地狱砖楼梯、台阶、墙体
            "nether_brick_slab", "nether_brick_stairs", "nether_brick_wall",
            "red_nether_brick_slab", "red_nether_brick_stairs", "red_nether_brick_wall",
            // fence_family：只保留oak_fence，其余栅栏、栅栏门可以互相替代
            "spruce_fence", "birch_fence", "jungle_fence", "acacia_fence", "dark_oak_fence",
            "mangrove_fence", "cherry_fence", "bamboo_fence", "crimson_fence", "warped_fence",
            "nether_brick_fence",
            "oak_fence_gate", "spruce_fence_gate", "birch_fence_gate", "jungle_fence_gate",
            "acacia_fence_gate", "dark_oak_fence_gate", "mangrove_fence_gate", "cherry_fence_gate",
            "bamboo_fence_gate", "crimson_fence_gate", "warped_fence_gate",
            // glass_family：玻璃片可以被玻璃块替代
            "glass_pane",
            "white_stained_glass_pane", "orange_stained_glass_pane", "magenta_stained_glass_pane",
            "light_blue_stained_glass_pane", "yellow_stained_glass_pane", "lime_stained_glass_pane",
            "pink_stained_glass_pane", "gray_stained_glass_pane", "light_gray_stained_glass_pane",
            "cyan_stained_glass_pane", "purple_stained_glass_pane", "blue_stained_glass_pane",
            "brown_stained_glass_pane", "green_stained_glass_pane", "red_stained_glass_pane",
            "black_stained_glass_pane",
            // 所有木墙（可以被木板替代）
            "oak_wall", "spruce_wall", "birch_wall", "jungle_wall", "acacia_wall", "dark_oak_wall",
            "mangrove_wall", "cherry_wall", "bamboo_wall",
            // smooth_stone 衍生
            "smooth_stone_slab", "smooth_stone_stairs"
        ));

        double blockPrice = 0.01;
        int added = 0;
        String[] buildingBlocks = {
            "oak_planks", "spruce_planks", "birch_planks", "jungle_planks", "acacia_planks", "dark_oak_planks",
            "mangrove_planks", "cherry_planks", "bamboo_planks", "crimson_planks", "warped_planks",
            "oak_log", "spruce_log", "birch_log", "jungle_log", "acacia_log", "dark_oak_log",
            "mangrove_log", "cherry_log", "bamboo_block", "crimson_log", "warped_log", "stripped_oak_log",
            "oak_wood", "spruce_wood", "birch_wood", "jungle_wood",
            "cobblestone", "stone", "granite", "diorite", "andesite",
            "cobbled_deepslate", "deepslate", "tuff", "calcite", "dripstone_block",
            "stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks", "chiseled_stone_bricks",
            "deepslate_bricks", "cracked_deepslate_bricks", "deepslate_tiles", "cracked_deepslate_tiles", "chiseled_deepslate",
            "bricks", "mud_bricks", "cracked_mud_bricks", "mud_block", "packed_mud",
            "netherrack", "nether_bricks", "cracked_nether_bricks", "chiseled_nether_bricks",
            "red_nether_bricks", "basalt", "polished_basalt", "blackstone", "polished_blackstone",
            "polished_blackstone_bricks", "cracked_polished_blackstone_bricks", "chiseled_polished_blackstone",
            "gilded_blackstone", "soul_sand", "soul_soil", "glowstone", "shroomlight",
            "end_stone", "end_stone_bricks", "purpur_block", "purpur_pillar",
            "obsidian", "crying_obsidian", "ice", "packed_ice", "blue_ice", "snow_block",
            "sand", "red_sand", "gravel", "clay", "terracotta",
            "white_terracotta", "orange_terracotta", "magenta_terracotta", "light_blue_terracotta",
            "yellow_terracotta", "lime_terracotta", "pink_terracotta", "gray_terracotta",
            "light_gray_terracotta", "cyan_terracotta", "purple_terracotta", "blue_terracotta",
            "brown_terracotta", "green_terracotta", "red_terracotta", "black_terracotta",
            "white_wool", "orange_wool", "magenta_wool", "light_blue_wool",
            "yellow_wool", "lime_wool", "pink_wool", "gray_wool",
            "light_gray_wool", "cyan_wool", "purple_wool", "blue_wool",
            "brown_wool", "green_wool", "red_wool", "black_wool",
            "white_concrete", "orange_concrete", "magenta_concrete", "light_blue_concrete",
            "yellow_concrete", "lime_concrete", "pink_concrete", "gray_concrete",
            "light_gray_concrete", "cyan_concrete", "purple_concrete", "blue_concrete",
            "brown_concrete", "green_concrete", "red_concrete", "black_concrete",
            "white_stained_glass", "orange_stained_glass", "magenta_stained_glass", "light_blue_stained_glass",
            "yellow_stained_glass", "lime_stained_glass", "pink_stained_glass", "gray_stained_glass",
            "light_gray_stained_glass", "cyan_stained_glass", "purple_stained_glass", "blue_stained_glass",
            "brown_stained_glass", "green_stained_glass", "red_stained_glass", "black_stained_glass",
            "glass", "tinted_glass",
            "oak_slab", "spruce_slab", "birch_slab", "jungle_slab", "acacia_slab", "dark_oak_slab",
            "mangrove_slab", "cherry_slab", "bamboo_slab", "crimson_slab", "warped_slab",
            "stone_slab", "cobblestone_slab", "granite_slab", "diorite_slab", "andesite_slab",
            "mossy_cobblestone_slab", "mossy_stone_brick_slab", "stone_brick_slab",
            "nether_brick_slab", "red_nether_brick_slab", "quartz_slab",
            "brick_slab", "mud_brick_slab", "deepslate_slab", "deepslate_brick_slab", "deepslate_tile_slab",
            "blackstone_slab", "polished_blackstone_slab", "polished_blackstone_brick_slab",
            "oak_stairs", "spruce_stairs", "birch_stairs", "jungle_stairs", "acacia_stairs", "dark_oak_stairs",
            "mangrove_stairs", "cherry_stairs", "bamboo_stairs", "crimson_stairs", "warped_stairs",
            "stone_stairs", "cobblestone_stairs", "granite_stairs", "diorite_stairs", "andesite_stairs",
            "mossy_cobblestone_stairs", "mossy_stone_brick_stairs", "stone_brick_stairs",
            "nether_brick_stairs", "red_nether_brick_stairs", "quartz_stairs",
            "brick_stairs", "mud_brick_stairs", "deepslate_stairs", "deepslate_brick_stairs", "deepslate_tile_stairs",
            "blackstone_stairs", "polished_blackstone_stairs", "polished_blackstone_brick_stairs",
            "oak_wall", "spruce_wall", "birch_wall", "jungle_wall", "acacia_wall", "dark_oak_wall",
            "mangrove_wall", "cherry_wall", "bamboo_wall",
            "cobblestone_wall", "stone_wall", "granite_wall", "diorite_wall", "andesite_wall",
            "mossy_cobblestone_wall", "mossy_stone_brick_wall", "stone_brick_wall",
            "nether_brick_wall", "red_nether_brick_wall",
            "brick_wall", "mud_brick_wall", "deepslate_wall", "deepslate_brick_wall", "deepslate_tile_wall",
            "blackstone_wall", "polished_blackstone_wall", "polished_blackstone_brick_wall",
            "oak_fence", "spruce_fence", "birch_fence", "jungle_fence", "acacia_fence", "dark_oak_fence",
            "mangrove_fence", "cherry_fence", "bamboo_fence", "crimson_fence", "warped_fence",
            "nether_brick_fence",
            "oak_fence_gate", "spruce_fence_gate", "birch_fence_gate", "jungle_fence_gate", "acacia_fence_gate", "dark_oak_fence_gate",
            "mangrove_fence_gate", "cherry_fence_gate", "bamboo_fence_gate", "crimson_fence_gate", "warped_fence_gate",
            "oak_door", "spruce_door", "birch_door", "jungle_door", "acacia_door", "dark_oak_door",
            "mangrove_door", "cherry_door", "bamboo_door", "crimson_door", "warped_door",
            "iron_door", "copper_door",
            "oak_trapdoor", "spruce_trapdoor", "birch_trapdoor", "jungle_trapdoor", "acacia_trapdoor", "dark_oak_trapdoor",
            "mangrove_trapdoor", "cherry_trapdoor", "bamboo_trapdoor", "crimson_trapdoor", "warped_trapdoor",
            "iron_trapdoor",
            "oak_pressure_plate", "spruce_pressure_plate", "birch_pressure_plate",
            "stone_pressure_plate", "polished_blackstone_pressure_plate",
            "light_weighted_pressure_plate", "heavy_weighted_pressure_plate",
            "oak_button", "spruce_button", "birch_button", "jungle_button", "acacia_button", "dark_oak_button",
            "mangrove_button", "cherry_button", "bamboo_button", "crimson_button", "warped_button",
            "stone_button", "polished_blackstone_button",
            "torch", "wall_torch", "soul_torch", "soul_wall_torch",
            "lantern", "soul_lantern", "jack_o_lantern",
            "sea_lantern",
            "oak_sign", "spruce_sign", "birch_sign", "jungle_sign", "acacia_sign", "dark_oak_sign",
            "mangrove_sign", "cherry_sign", "bamboo_sign", "crimson_sign", "warped_sign",
            "oak_hanging_sign", "spruce_hanging_sign", "birch_hanging_sign",
            "ladder", "scaffolding", "vine", "glow_lichen",
            "hay_block",
            "mossy_cobblestone", "moss_block",
            "pumpkin", "jack_o_lantern", "melon",
            "bookshelf", "chiseled_bookshelf",
            "sponge", "wet_sponge",
            "prismarine", "prismarine_bricks", "dark_prismarine",
            "slime_block", "honey_block",
            "bone_block",
            "tuff", "tuff_bricks", "cracked_tuff_bricks", "chiseled_tuff",
            "polished_tuff", "tuff_slab", "tuff_stairs", "tuff_wall",
            "polished_deepslate", "polished_deepslate_slab", "polished_deepslate_stairs", "polished_deepslate_wall",
            "smooth_stone", "smooth_stone_slab", "smooth_stone_stairs",
            "polished_granite", "polished_diorite", "polished_andesite",
            "polished_granite_slab", "polished_diorite_slab", "polished_andesite_slab",
            "polished_granite_stairs", "polished_diorite_stairs", "polished_andesite_stairs",
            "polished_granite_wall", "polished_diorite_wall", "polished_andesite_wall",
            "smooth_quartz", "quartz_pillar", "quartz_bricks", "chiseled_quartz_block",
            "smooth_quartz_slab", "quartz_brick_slab",
            "smooth_quartz_stairs", "quartz_brick_stairs",
            "smooth_sandstone", "cut_sandstone", "chiseled_sandstone", "sandstone",
            "smooth_red_sandstone", "cut_red_sandstone", "chiseled_red_sandstone", "red_sandstone",
            "sandstone_slab", "cut_sandstone_slab", "smooth_sandstone_slab",
            "red_sandstone_slab", "cut_red_sandstone_slab", "smooth_red_sandstone_slab",
            "sandstone_stairs", "smooth_sandstone_stairs",
            "red_sandstone_stairs", "smooth_red_sandstone_stairs",
            "sandstone_wall", "red_sandstone_wall",
            "end_stone_brick_stairs", "end_stone_brick_slab", "end_stone_brick_wall",
            "purpur_stairs", "purpur_slab",
            "chain", "iron_bars",
            "lectern", "composter", "barrel", "chest", "trapped_chest",
            "ender_chest",
            "dispenser", "dropper", "hopper",
            "piston", "sticky_piston", "observer",
            "tnt", "respawn_anchor",
            "beacon", "conduit",
            "enchanting_table", "anvil", "chipped_anvil", "damaged_anvil",
            "crafting_table", "fletching_table", "smithing_table", "cartography_table",
            "loom", "stonecutter", "grindstone",
            "brewing_stand", "cauldron",
            "furnace", "blast_furnace", "smoker", "campfire", "soul_campfire",
            "beehive", "bee_nest",
            "flower_pot",
            "white_bed", "orange_bed", "magenta_bed", "light_blue_bed",
            "yellow_bed", "lime_bed", "pink_bed", "gray_bed",
            "light_gray_bed", "cyan_bed", "purple_bed", "blue_bed",
            "brown_bed", "green_bed", "red_bed", "black_bed",
            "candle",
            "white_candle", "orange_candle", "magenta_candle", "light_blue_candle",
            "yellow_candle", "lime_candle", "pink_candle", "gray_candle",
            "light_gray_candle", "cyan_candle", "purple_candle", "blue_candle",
            "brown_candle", "green_candle", "red_candle", "black_candle",
            "poppy", "dandelion", "blue_orchid", "allium", "azure_bluet", "red_tulip",
            "orange_tulip", "white_tulip", "pink_tulip", "oxeye_daisy", "cornflower",
            "lily_of_the_valley", "wither_rose", "sunflower", "lilac", "rose_bush", "peony",
            "oak_leaves", "spruce_leaves", "birch_leaves", "jungle_leaves", "acacia_leaves",
            "dark_oak_leaves", "mangrove_leaves", "cherry_leaves", "azalea_leaves",
            "flowering_azalea_leaves",
            "oak_sapling", "spruce_sapling", "birch_sapling", "jungle_sapling",
            "acacia_sapling", "dark_oak_sapling", "mangrove_sapling", "cherry_sapling",
            "cactus", "sugar_cane", "bamboo", "kelp", "dried_kelp_block",
            "brown_mushroom", "red_mushroom", "brown_mushroom_block", "red_mushroom_block",
            "mycelium", "podzol", "grass_block", "dirt", "coarse_dirt", "rooted_dirt",
            "farmland", "dirt_path", "grass_path",
            "cobweb", "string"
        };
        for (String block : buildingBlocks) {
            if (MEMBERS_TO_SKIP.contains(block)) continue;
            String key = "minecraft:" + block;
            if (existingKeys.contains(key)) continue;
            Item item = getItemFromKey(key);
            if (item == null) continue;
            defaultItems.add(new ShopItem(key, blockPrice, blockPrice * 0.8,
                    blockPrice * 64, blockPrice * 0.8 * 64,
                    64, 64, true, true,
                    ShopItem.BuyPermission.CITIZEN_ONLY));
            existingKeys.add(key);
            added++;
        }

        // 矿石类方块单独设置高价，防止玩家恶意刷矿
        java.util.Map<String, Double> preciousBlockPrices = new java.util.HashMap<>();
       // preciousBlockPrices.put("minecraft:iron_block", 0.09);      // 9个铁锭
       // preciousBlockPrices.put("minecraft:gold_block", 0.81);      // 9个金锭
       //preciousBlockPrices.put("minecraft:diamond_block", 8.1);    // 9个钻石
       // preciousBlockPrices.put("minecraft:emerald_block", 8.1);    // 9个绿宝石
       // preciousBlockPrices.put("minecraft:netherite_block", 81.0); // 9个下界合金锭（极高价值）
       // preciousBlockPrices.put("minecraft:coal_block", 0.09);      // 9个煤炭
       // preciousBlockPrices.put("minecraft:redstone_block", 0.81);  // 9个红石
       // preciousBlockPrices.put("minecraft:lapis_block", 0.81);     // 9个青金石
        preciousBlockPrices.put("minecraft:quartz_block", 0.09);    // 9个石英
       // preciousBlockPrices.put("minecraft:copper_block", 0.09);    // 9个铜锭
        preciousBlockPrices.put("minecraft:exposed_copper", 0.09);
        preciousBlockPrices.put("minecraft:weathered_copper", 0.09);
        preciousBlockPrices.put("minecraft:oxidized_copper", 0.09);
        preciousBlockPrices.put("minecraft:cut_copper", 0.09);
        preciousBlockPrices.put("minecraft:exposed_cut_copper", 0.09);
        preciousBlockPrices.put("minecraft:weathered_cut_copper", 0.09);
        preciousBlockPrices.put("minecraft:oxidized_cut_copper", 0.09);
        preciousBlockPrices.put("minecraft:waxed_copper_block", 0.09);
        preciousBlockPrices.put("minecraft:waxed_exposed_copper", 0.09);
        preciousBlockPrices.put("minecraft:waxed_weathered_copper", 0.09);
        preciousBlockPrices.put("minecraft:waxed_oxidized_copper", 0.09);
        preciousBlockPrices.put("minecraft:waxed_cut_copper", 0.09);
        preciousBlockPrices.put("minecraft:waxed_exposed_cut_copper", 0.09);
        preciousBlockPrices.put("minecraft:waxed_weathered_cut_copper", 0.09);
        preciousBlockPrices.put("minecraft:waxed_oxidized_cut_copper", 0.09);
        preciousBlockPrices.put("minecraft:amethyst_block", 0.45);   // 紫水晶块
        preciousBlockPrices.put("minecraft:budding_amethyst", 0.45); // 紫水晶母岩

        for (java.util.Map.Entry<String, Double> entry : preciousBlockPrices.entrySet()) {
            String key = entry.getKey();
            if (existingKeys.contains(key)) continue;
            Item item = getItemFromKey(key);
            if (item == null) continue;
            double price = entry.getValue();
            defaultItems.add(new ShopItem(key, price, price * 0.8,
                    price * 64, price * 0.8 * 64,
                    64, 64, true, true,
                    ShopItem.BuyPermission.CITIZEN_ONLY));
            existingKeys.add(key);
            added++;
        }
        if (added > 0) {
            saveShop(defaultName, defaultItems);
            SimUKraftExtra.LOGGER.info("Added {} missing building materials to default shop (total: {})", added, defaultItems.size());
        } else if (isNew) {
            saveShop(defaultName, defaultItems);
            SimUKraftExtra.LOGGER.info("Created default shop with {} items", defaultItems.size());
        }
    }
}