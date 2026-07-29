package com.sim.u.kraft.shop;

import com.sim.u.kraft.extra.SimUKraftExtra;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.*;

public enum ItemCategoryType {
    ALL("all", "screen.simukraftextra.category.all"),
    FAVORITE("favorite", "screen.simukraftextra.category.favorite"),
    BUILDING("building", "screen.simukraftextra.category.building"),
    DECORATION("decoration", "screen.simukraftextra.category.decoration"),
    TOOLS("tools", "screen.simukraftextra.category.tools"),
    WEAPONS("weapons", "screen.simukraftextra.category.weapons"),
    ARMOR("armor", "screen.simukraftextra.category.armor"),
    FOOD("food", "screen.simukraftextra.category.food"),
    MATERIALS("materials", "screen.simukraftextra.category.materials"),
    REDSTONE("redstone", "screen.simukraftextra.category.redstone"),
    TRANSPORTATION("transportation", "screen.simukraftextra.category.transportation"),
    NATURAL("natural", "screen.simukraftextra.category.natural"),
    FUNCTIONAL("functional", "screen.simukraftextra.category.functional"),
    SPAWN_EGGS("spawn_eggs", "screen.simukraftextra.category.spawn_eggs"),
    MISCELLANEOUS("miscellaneous", "screen.simukraftextra.category.miscellaneous");

    private final String id;
    private final String translationKey;

    ItemCategoryType(String id, String translationKey) {
        this.id = id;
        this.translationKey = translationKey;
    }

    public String id() {
        return id;
    }

    public String translationKey() {
        return translationKey;
    }

    private static final Map<Item, ItemCategoryType> creativeTabCache = new IdentityHashMap<>();
    private static boolean cacheBuilt = false;

    public static synchronized void buildCreativeTabCache() {
        if (cacheBuilt) return;
        cacheBuilt = true;

        Map<String, ItemCategoryType> tabNameMapping = new HashMap<>();
        tabNameMapping.put("building_blocks", BUILDING);
        tabNameMapping.put("colored_blocks", DECORATION);
        tabNameMapping.put("natural", NATURAL);
        tabNameMapping.put("functional", FUNCTIONAL);
        tabNameMapping.put("redstone_blocks", REDSTONE);
        tabNameMapping.put("tools", TOOLS);
        tabNameMapping.put("combat", WEAPONS);
        tabNameMapping.put("food_and_drinks", FOOD);
        tabNameMapping.put("ingredients", MATERIALS);
        tabNameMapping.put("spawn_eggs", SPAWN_EGGS);

        try {
            for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
                if (tab == null) continue;
                String tabName = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab) != null
                        ? BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab).getPath()
                        : "";
                ItemCategoryType category = tabNameMapping.get(tabName);
                if (category == null) continue;

                try {
                    java.lang.reflect.Method buildMethod = CreativeModeTab.class.getMethod("buildContents", CreativeModeTab.ItemDisplayParameters.class);
                    java.lang.reflect.Method getDisplayMethod = CreativeModeTab.class.getMethod("getDisplayItems");

                    java.lang.reflect.Constructor<?> paramsCtor = null;
                    for (java.lang.reflect.Constructor<?> c : CreativeModeTab.ItemDisplayParameters.class.getDeclaredConstructors()) {
                        if (c.getParameterCount() >= 2) {
                            paramsCtor = c;
                            break;
                        }
                    }
                    if (paramsCtor == null) continue;
                    paramsCtor.setAccessible(true);

                    Object params;
                    if (paramsCtor.getParameterCount() == 3) {
                        params = paramsCtor.newInstance(
                                FeatureFlags.REGISTRY.allFlags(),
                                true,
                                (java.util.function.Supplier<List<CreativeModeTab>>) () -> CreativeModeTabs.allTabs()
                        );
                    } else {
                        params = paramsCtor.newInstance(FeatureFlags.REGISTRY.allFlags(), true);
                    }

                    buildMethod.invoke(tab, params);
                    @SuppressWarnings("unchecked")
                    List<ItemStack> displayItems = (List<ItemStack>) getDisplayMethod.invoke(tab);

                    for (ItemStack stack : displayItems) {
                        if (stack == null || stack.isEmpty()) continue;
                        Item item = stack.getItem();
                        if (item == null) continue;
                        if (!creativeTabCache.containsKey(item)) {
                            if (category == WEAPONS) {
                                String desc = item.getDescriptionId().toLowerCase();
                                if (desc.contains("helmet") || desc.contains("chestplate")
                                        || desc.contains("leggings") || desc.contains("boots")
                                        || desc.contains("armor")) {
                                    creativeTabCache.put(item, ARMOR);
                                    continue;
                                }
                            }
                            creativeTabCache.put(item, category);
                        }
                    }
                } catch (Throwable inner) {
                    // skip this tab
                }
            }
        } catch (Throwable t) {
            SimUKraftExtra.LOGGER.warn("Failed to build creative tab cache: {}", t.getMessage());
        }
    }

    public static ItemCategoryType fromItem(Item item) {
        if (item == null) return MISCELLANEOUS;

        if (!cacheBuilt) buildCreativeTabCache();
        ItemCategoryType fromTab = creativeTabCache.get(item);
        if (fromTab != null) return fromTab;

        String itemName = item.getDescriptionId().toLowerCase();

        if (isWeapon(itemName)) return WEAPONS;
        if (isArmor(itemName)) return ARMOR;
        if (isTool(itemName)) return TOOLS;
        if (isFood(itemName)) return FOOD;
        if (isRedstone(itemName)) return REDSTONE;
        if (isTransportation(itemName)) return TRANSPORTATION;
        if (isBuilding(itemName)) return BUILDING;
        if (isDecoration(itemName)) return DECORATION;
        if (isMaterial(itemName)) return MATERIALS;

        return MISCELLANEOUS;
    }

    private static boolean isWeapon(String itemName) {
        Set<String> keywords = new HashSet<>(Arrays.asList(
            "sword", "bow", "crossbow", "trident", "shield", "axe", "spear"
        ));
        for (String keyword : keywords) {
            if (itemName.contains(keyword)) return true;
        }
        return false;
    }

    private static boolean isArmor(String itemName) {
        Set<String> keywords = new HashSet<>(Arrays.asList(
            "helmet", "chestplate", "leggings", "boots", "armor", "turtle"
        ));
        for (String keyword : keywords) {
            if (itemName.contains(keyword)) return true;
        }
        return false;
    }

    private static boolean isTool(String itemName) {
        Set<String> keywords = new HashSet<>(Arrays.asList(
            "pickaxe", "shovel", "hoe", "fishing_rod", "shears", "flint_and_steel",
            "brush", "carrot_on_a_stick", "warped_fungus_on_a_stick"
        ));
        for (String keyword : keywords) {
            if (itemName.contains(keyword)) return true;
        }
        return false;
    }

    private static boolean isFood(String itemName) {
        Set<String> keywords = new HashSet<>(Arrays.asList(
            "apple", "bread", "beef", "porkchop", "chicken", "salmon", "cod",
            "tropical_fish", "pufferfish", "carrot", "potato", "beetroot", "melon",
            "pumpkin_pie", "cake", "cookie", "mushroom_stew", "rabbit", "mutton",
            "egg", "berries", "chorus_fruit", "dried_kelp", "honey_bottle", "wheat",
            "cooked", "soup", "stew", "fish", "steak", "baked", "sugar", "cocoa",
            "sweet", "glow_berries", "rotten_flesh"
        ));
        for (String keyword : keywords) {
            if (itemName.contains(keyword)) return true;
        }
        return false;
    }

    private static boolean isRedstone(String itemName) {
        Set<String> keywords = new HashSet<>(Arrays.asList(
            "redstone", "repeater", "comparator", "dispenser", "dropper", "hopper",
            "observer", "piston", "sticky_piston", "lever", "pressure_plate",
            "tripwire", "button", "note_block", "jukebox", "target", "sculk",
            "sensor", "catalyst", "vein", "shrieker"
        ));
        for (String keyword : keywords) {
            if (itemName.contains(keyword)) return true;
        }
        return false;
    }

    private static boolean isTransportation(String itemName) {
        Set<String> keywords = new HashSet<>(Arrays.asList(
            "minecart", "rail", "boat", "elytra", "saddle", "name_tag", "horse_armor",
            "door", "trapdoor", "fence_gate", "carpet", "ladder"
        ));
        for (String keyword : keywords) {
            if (itemName.contains(keyword)) return true;
        }
        return false;
    }

    private static boolean isBuilding(String itemName) {
        Set<String> keywords = new HashSet<>(Arrays.asList(
            "cobblestone", "stone", "bricks", "wall", "slab", "stairs", "fence",
            "granite", "diorite", "andesite", "sandstone", "bedrock", "obsidian",
            "respawn_anchor", "dirt", "gravel", "sand", "clay", "farmland", "log",
            "planks", "glass", "glass_pane", "iron_bars", "blackstone", "netherrack",
            "nether_brick", "quartz", "end_stone", "purpur", "spawner", "chest",
            "barrel", "shulker_box", "ender_chest", "furnace", "blast_furnace",
            "smoker", "crafting_table", "enchanting_table", "beacon", "anvil",
            "fletching_table", "cartography_table", "loom", "stonecutter", "grindstone",
            "smithing_table", "brewing_stand", "composter", "bell", "lectern",
            "campfire", "torch", "lantern", "candle", "flower_pot", "brick",
            "stairs", "door", "trapdoor", "frame", "tile"
        ));
        for (String keyword : keywords) {
            if (itemName.contains(keyword)) return true;
        }
        return false;
    }

    private static boolean isDecoration(String itemName) {
        Set<String> keywords = new HashSet<>(Arrays.asList(
            "bamboo", "grass", "fern", "flower", "dandelion", "poppy", "orchid",
            "allium", "tulip", "daisy", "cornflower", "lily", "rose", "sunflower",
            "lilac", "peony", "item_frame", "painting", "map", "ink_sac",
            "bone_meal", "dye", "feather", "leather", "copper", "tinted_glass",
            "shroomlight", "soul_soil", "soul_sand", "gilded_blackstone", "fungus",
            "roots", "sprouts", "vines", "basalt", "magma_block", "bone_block",
            "moss", "azalea", "spore_blossom", "dripleaf", "pitcher_pod",
            "glow_lichen", "ice", "firework", "turtle_egg", "cactus", "sugar_cane",
            "snow", "snowball", "snow_block", "powder_snow"
        ));
        for (String keyword : keywords) {
            if (itemName.contains(keyword)) return true;
        }
        return false;
    }

    private static boolean isMaterial(String itemName) {
        Set<String> keywords = new HashSet<>(Arrays.asList(
            "raw_iron", "raw_copper", "raw_gold", "copper_ingot", "gold_ingot",
            "iron_ingot", "diamond", "emerald", "lapis_lazuli", "quartz",
            "netherite_ingot", "netherite_scrap", "cobweb", "mycelium",
            "sand", "gravel", "clay", "cobblestone", "stone", "brick", "bone",
            "string", "slime_ball", "spider_eye", "blaze_powder", "blaze_rod",
            "ghast_tear", "nether_wart", "wither_skeleton_skull", "skeleton_skull",
            "creeper_head", "dragon_head", "piglin_head", "zombie_head", "player_head",
            "mushroom", "bucket", "glass_bottle", "dragon_egg", "shulker_shell",
            "nether_star", "end_crystal", "totem_of_undying", "ender_eye", "ender_pearl",
            "glistering_melon", "magma_cream", "gunpowder", "rotten_flesh",
            "chainmail", "leather", "golden", "bone", "feather", "leather"
        ));
        for (String keyword : keywords) {
            if (itemName.contains(keyword)) return true;
        }
        return false;
    }
}