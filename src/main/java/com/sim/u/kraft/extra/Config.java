package com.sim.u.kraft.extra;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLE_SHOP_SYSTEM;
    public static final ModConfigSpec.BooleanValue ENABLE_SHOP_EDIT;
    public static final ModConfigSpec.BooleanValue ENABLE_BUILDER_SUPPLY;
    public static final ModConfigSpec.IntValue BUILDER_SUPPLY_SCAN_INTERVAL;
    public static final ModConfigSpec.IntValue BUILDER_SUPPLY_CHEST_RADIUS;
    public static final ModConfigSpec.BooleanValue ENABLE_CITIZEN_AUTOFEED;
    public static final ModConfigSpec.BooleanValue ENABLE_ROAD_MATERIAL;
    public static final ModConfigSpec.BooleanValue ENABLE_ROAD_AUTO_BUY;

    static {
        BUILDER.comment("功能开关配置").push("features");

        BUILDER.comment("道路系统").push("road");
        ENABLE_ROAD_MATERIAL = BUILDER.comment("道路建造是否需要材料费用（关闭则免费建造）")
                .define("enableMaterial", true);
        ENABLE_ROAD_AUTO_BUY = BUILDER.comment("道路建造材料是否自动从商店购买（使用市民资金接口，关闭则需玩家自己准备材料）")
                .define("enableAutoBuy", true);
        BUILDER.pop();

        BUILDER.comment("商店系统").push("shop");
        ENABLE_SHOP_SYSTEM = BUILDER.comment("是否启用商店系统")
                .define("enable", true);
        ENABLE_SHOP_EDIT = BUILDER.comment("是否启用商店编辑模式（关闭则只能查看商店，不能创建/编辑/删除）")
                .define("enableEdit", true);
        ENABLE_BUILDER_SUPPLY = BUILDER.comment("是否启用建造材料自动供应（建造市民箱子里缺少材料时自动从商店购买）")
                .define("enableBuilderSupply", true);
        BUILDER_SUPPLY_SCAN_INTERVAL = BUILDER.comment("建造材料自动供应扫描间隔（tick，默认100=5秒）")
                .defineInRange("scanInterval", 100, 20, 1200);
        BUILDER_SUPPLY_CHEST_RADIUS = BUILDER.comment("建造点附近箱子搜索半径（格，默认4）")
                .defineInRange("chestRadius", 4, 1, 10);
        BUILDER.pop();

        BUILDER.comment("市民自动进食").push("citizenAutoFeed");
        ENABLE_CITIZEN_AUTOFEED = BUILDER.comment("是否启用市民自动进食功能（市民在早中晚三个时间点自动购买食物补充饥饿值）")
                .define("enable", true);
        BUILDER.pop();

        BUILDER.pop();
    }

    static final ModConfigSpec SPEC = BUILDER.build();
}