package com.sim.u.kraft.extra;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLE_TRANSFER;
    public static final ModConfigSpec.BooleanValue ENABLE_ITEM_TRADE;
    public static final ModConfigSpec.BooleanValue ENABLE_GLOBAL_MARKET;
    public static final ModConfigSpec.BooleanValue ENABLE_LOAN;
    public static final ModConfigSpec.BooleanValue ENABLE_STOCK_SYSTEM;
    public static final ModConfigSpec.BooleanValue ENABLE_SHOP_SYSTEM;
    public static final ModConfigSpec.BooleanValue ENABLE_SHOP_EDIT;
    public static final ModConfigSpec.BooleanValue ENABLE_BUILDER_SUPPLY;
    public static final ModConfigSpec.IntValue BUILDER_SUPPLY_SCAN_INTERVAL;
    public static final ModConfigSpec.IntValue BUILDER_SUPPLY_CHEST_RADIUS;
    public static final ModConfigSpec.BooleanValue ENABLE_AUCTION;
    public static final ModConfigSpec.IntValue AUCTION_MAX_DURATION_HOURS;
    public static final ModConfigSpec.IntValue AUCTION_MIN_DURATION_HOURS;
    public static final ModConfigSpec.DoubleValue AUCTION_DEFAULT_MIN_BID_INCREMENT;
    public static final ModConfigSpec.IntValue AUCTION_END_CHECK_INTERVAL;
    public static final ModConfigSpec.BooleanValue ENABLE_CITIZEN_AUTOFEED;

    static {
        BUILDER.comment("功能开关配置").push("features");

        BUILDER.comment("转账功能").push("transfer");
        ENABLE_TRANSFER = BUILDER.comment("是否启用转账功能")
                .define("enable", true);
        BUILDER.pop();

        BUILDER.comment("物品交易功能").push("itemTrade");
        ENABLE_ITEM_TRADE = BUILDER.comment("是否启用物品交易功能")
                .define("enable", false);
        BUILDER.pop();

        BUILDER.comment("全球市场功能").push("globalMarket");
        ENABLE_GLOBAL_MARKET = BUILDER.comment("是否启用全球市场功能")
                .define("enable", false);
        BUILDER.pop();

        BUILDER.comment("贷款功能").push("loan");
        ENABLE_LOAN = BUILDER.comment("是否启用贷款功能")
                .define("enable", true);
        BUILDER.pop();

        BUILDER.comment("股票系统").push("stock");
        ENABLE_STOCK_SYSTEM = BUILDER.comment("是否启用股票系统")
                .define("enable", true);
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

        BUILDER.comment("拍卖系统").push("auction");
        ENABLE_AUCTION = BUILDER.comment("是否启用拍卖系统")
                .define("enable", true);
        AUCTION_MAX_DURATION_HOURS = BUILDER.comment("拍卖最大持续时间（小时）")
                .defineInRange("maxDurationHours", 168, 1, 720);
        AUCTION_MIN_DURATION_HOURS = BUILDER.comment("拍卖最小持续时间（小时）")
                .defineInRange("minDurationHours", 1, 1, 168);
        AUCTION_DEFAULT_MIN_BID_INCREMENT = BUILDER.comment("默认最低加价幅度")
                .defineInRange("defaultMinBidIncrement", 1.0, 0.1, 1000.0);
        AUCTION_END_CHECK_INTERVAL = BUILDER.comment("拍卖到期检查间隔（tick）")
                .defineInRange("endCheckInterval", 1200, 100, 6000);
        BUILDER.pop();

        BUILDER.comment("市民自动进食").push("citizenAutoFeed");
        ENABLE_CITIZEN_AUTOFEED = BUILDER.comment("是否启用市民自动进食功能（市民在早中晚三个时间点自动购买食物补充饥饿值）")
                .define("enable", true);
        BUILDER.pop();

        BUILDER.pop();
    }

    static final ModConfigSpec SPEC = BUILDER.build();
}