package com.sim.u.kraft.extra;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLE_SHOP_SYSTEM;
    public static final ModConfigSpec.BooleanValue ENABLE_SHOP_EDIT;
    public static final ModConfigSpec.BooleanValue ENABLE_ROAD_MATERIAL;
    public static final ModConfigSpec.BooleanValue ENABLE_ROAD_AUTO_BUY;

    static {
        BUILDER.comment("功能开关配置").push("features");

        BUILDER.comment("道路系统").push("road");
        ENABLE_ROAD_MATERIAL = BUILDER.comment("道路建造是否需要材料费用（关闭则免费建造）")
                .define("enableMaterial", true);
        ENABLE_ROAD_AUTO_BUY = BUILDER.comment("道路建造材料是否自动从商店购买（关闭则需玩家自己准备材料）")
                .define("enableAutoBuy", true);
        BUILDER.pop();

        BUILDER.comment("商店系统").push("shop");
        ENABLE_SHOP_SYSTEM = BUILDER.comment("是否启用商店系统")
                .define("enable", true);
        ENABLE_SHOP_EDIT = BUILDER.comment("是否启用商店编辑模式（关闭则只能查看商店，不能创建/编辑/删除）")
                .define("enableEdit", true);
        BUILDER.pop();

        BUILDER.pop();
    }

    static final ModConfigSpec SPEC = BUILDER.build();
}