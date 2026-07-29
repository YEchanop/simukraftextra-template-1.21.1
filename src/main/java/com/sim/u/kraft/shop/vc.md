# 商店系统模块（shop）

> 本文档由源码分析自动生成，涵盖模块概述、文件列表、核心功能、配置项、数据结构、权限系统及注意事项。

---

## 1. 模块概述

`shop` 模块是 SimUKraftExtra 的核心经济子系统，提供**城市资金交易的商店系统**。玩家和市民（NPC）都可以从商店购买物品，玩家也可以出售物品给商店，所有交易通过城市金库结算。

模块特性：
- **城市资金交易**：购买从城市扣款，出售存入城市
- **权限控制**：支持三种购买权限（仅市民、仅玩家、两者皆可）
- **价格体系**：支持单价和组价（64 个），支持出售价
- **数量限制**：支持单次购买/出售数量限制，或无限购买/出售
- **多商店支持**：支持创建多个商店配置文件
- **建造供应集成**：市民自动从商店购买建造材料

---

## 2. 文件列表

模块目录 `src/main/java/com/sim/u/kraft/shop/` 下共 11 个文件：

| 文件 | 作用 |
|------|------|
| `ShopService.java` | 商店服务核心：购买、出售、商店管理 |
| `ShopConfig.java` | 商店配置管理：加载、保存、创建默认商店 |
| `ShopItem.java` | 商店物品数据模型：价格、权限、数量限制 |
| `ShopScreen.java` | 商店界面：浏览、购买、出售 |
| `ShopItemSelectScreen.java` | 物品选择界面：添加物品到商店 |
| `ItemCategoryType.java` | 物品分类枚举：建筑材料、矿石、食物等 |
| `commands/ShopCommand.java` | `/shop` 指令：打开商店界面 |
| `network/ShopBuyPacket.java` | 购买网络包 |
| `network/ShopSellPacket.java` | 出售网络包 |
| `network/ShopResultPacket.java` | 交易结果网络包 |
| `network/GetCityBalancePacket.java` | 获取城市余额网络包 |
| `network/CityBalancePacket.java` | 城市余额响应网络包 |

---

## 3. 核心功能

### 3.1 购买物品 `buyItem`

#### 3.1.1 玩家购买
1. 检查数量 > 0
2. 检查是否超过单次购买限制（`maxBuyQuantity`）
3. 检查购买权限（`checkBuyPermission`）
4. 检查玩家是否加入城市
5. 检查城市余额是否足够
6. 从城市扣款（`withdrawCityFunds`）
7. 物品添加到玩家背包，背包满则掉落

#### 3.1.2 市民自动购买 `buyItemForCity`
1. 检查数量 > 0
2. 检查城市余额是否足够
3. 从城市扣款（`actor = null`，市民购买不需要玩家在线）
4. 返回购买结果（物品由调用方处理）

**差异**：市民购买不检查单次购买限制，确保建造材料买齐。

### 3.2 出售物品 `sellItem`
1. 检查数量 > 0
2. 检查是否超过单次出售限制（`maxSellQuantity`）
3. 检查玩家背包是否有足够物品
4. 从背包移除物品
5. 检查玩家是否加入城市
6. 存款到城市（`depositCityFunds`）

### 3.3 商店管理

| 方法 | 作用 |
|------|------|
| `getShopNames()` | 获取所有商店名称列表 |
| `getShopItems(shopName)` | 获取商店物品列表 |
| `createShop(shopName, items)` | 创建新商店 |
| `deleteShop(shopName)` | 删除商店 |
| `addItemToShop(shopName, item)` | 添加物品到商店 |
| `removeItemFromShop(shopName, itemKey)` | 从商店移除物品 |
| `updateItemInShop(shopName, itemKey, ...)` | 更新物品价格和限制 |

---

## 4. 商店配置

### 4.1 配置文件位置
```
./config/simukraftextra/shops/
├── default.json    # 默认商店
├── vip.json        # VIP 商店（示例）
└── ...
```

### 4.2 配置文件格式
```json
[
  {
    "item": "minecraft:oak_planks",
    "buyPrice": 0.01,
    "sellPrice": 0.005,
    "buyPricePerStack": 0.64,
    "sellPricePerStack": 0.32,
    "maxBuyQuantity": 64,
    "maxSellQuantity": 64,
    "unlimitedBuy": false,
    "unlimitedSell": false,
    "buyPermission": "BOTH"
  }
]
```

### 4.3 默认商店 `createDefaultShop`
首次加载时自动创建 `default.json`，包含：
- **建筑材料**：原木、木板、石材、玻璃、羊毛等
- **矿石类**：铁块、金块、钻石块、下界合金块（高价）
- **装饰类**：楼梯、台阶、栅栏等
- **红石类**：红石、活塞、观察者等
- **食物类**：面包、牛排、胡萝卜等
- **刷怪蛋**：各种动物刷怪蛋

**价格设置原则**：
- 普通建筑材料：0.01~0.05 金币/个
- 矿石类方块：高价（防止玩家恶意刷矿）
  - 铁块：0.09 金币/个
  - 金块：0.81 金币/个
  - 钻石块：8.1 金币/个
  - 下界合金块：81.0 金币/个

---

## 5. 数据结构

### 5.1 `ShopItem`

| 字段 | 类型 | 说明 |
|------|------|------|
| `itemKey` | String | 物品键（如 `minecraft:oak_planks`） |
| `buyPrice` | double | 购买单价（金币/个） |
| `sellPrice` | double | 出售单价（金币/个） |
| `buyPricePerStack` | double | 购买组价（金币/64个） |
| `sellPricePerStack` | double | 出售组价（金币/64个） |
| `maxBuyQuantity` | int | 单次最大购买数量 |
| `maxSellQuantity` | int | 单次最大出售数量 |
| `unlimitedBuy` | boolean | 是否无限购买 |
| `unlimitedSell` | boolean | 是否无限出售 |
| `buyPermission` | BuyPermission | 购买权限 |

### 5.2 `BuyPermission` 枚举

| 值 | 说明 |
|----|------|
| `CITIZEN_ONLY` | 仅市民（NPC）可购买，玩家不能买 |
| `PLAYER_ONLY` | 仅玩家可购买 |
| `BOTH` | 玩家和市民都可购买 |

### 5.3 `ItemCategoryType` 枚举

| 值 | 说明 |
|----|------|
| `BUILDING_BLOCKS` | 建筑方块 |
| `COLORED_BLOCKS` | 彩色方块 |
| `NATURAL_BLOCKS` | 自然方块 |
| `FUNCTIONAL_BLOCKS` | 功能方块 |
| `REDSTONE` | 红石 |
| `FOOD` | 食物 |
| `TOOLS` | 工具 |
| `COMBAT` | 战斗 |
| `SPAWN_EGGS` | 刷怪蛋 |
| `OTHER` | 其他 |

---

## 6. 权限系统

### 6.1 购买权限检查 `checkBuyPermission`

```java
private static boolean checkBuyPermission(ServerPlayer player, ShopItem shopItem) {
    ShopItem.BuyPermission permission = shopItem.buyPermission();
    // CITIZEN_ONLY: 只有市民（NPC）能购买，玩家不能买
    if (permission == ShopItem.BuyPermission.CITIZEN_ONLY) {
        return false; // 玩家调用时返回 false
    }
    // PLAYER_ONLY: 只有玩家能购买
    if (permission == ShopItem.BuyPermission.PLAYER_ONLY) {
        return true;
    }
    // BOTH: 都能买
    return true;
}
```

### 6.2 应用场景
- **`CITIZEN_ONLY`**：建筑材料（市民自动购买建造材料，防止玩家刷材料）
- **`PLAYER_ONLY`**：特殊物品（仅玩家可购买）
- **`BOTH`**：普通物品（玩家和市民都可购买）

---

## 7. 价格计算

### 7.1 单价购买
```java
totalPrice = buyPrice * quantity
```

### 7.2 组价购买
```java
totalPrice = buyPricePerStack * (quantity / 64) + buyPrice * (quantity % 64)
```

### 7.3 汉化物品名称 `getItemName`
采用 5 层 fallback：
1. `Item.getDisplayName().getString()`
2. `Block.getName().getString()`
3. `Component.translatable("block.xxx.yyy")`
4. `Component.translatable("item.xxx.yyy")`
5. 返回原始 `itemKey`

---

## 8. 关键类和方法

### 8.1 `ShopService`
| 方法 | 作用 |
|------|------|
| `buyItem(player, shopItem, quantity)` | 玩家购买物品 |
| `buyItemForCity(level, cityId, cityName, shopItem, quantity)` | 市民自动购买 |
| `sellItem(player, shopItem, quantity)` | 出售物品 |
| `getShopNames()` | 获取商店名称列表 |
| `getShopItems(shopName)` | 获取商店物品 |
| `createShop(shopName, items)` | 创建商店 |
| `deleteShop(shopName)` | 删除商店 |
| `addItemToShop(shopName, item)` | 添加物品 |
| `removeItemFromShop(shopName, itemKey)` | 移除物品 |
| `updateItemInShop(...)` | 更新物品 |

### 8.2 `ShopConfig`
| 方法 | 作用 |
|------|------|
| `loadShop(shopName)` | 加载商店配置 |
| `saveShop(shopName, items)` | 保存商店配置 |
| `getShopNames()` | 获取商店名称列表 |
| `shopExists(shopName)` | 检查商店是否存在 |
| `createDefaultShop()` | 创建默认商店 |

### 8.3 `ShopItem`
| 方法 | 作用 |
|------|------|
| `getItem()` | 获取物品实例 |
| `createStack(count)` | 创建物品栈 |
| `getItemName()` | 获取物品显示名称（汉化） |
| `buyPriceForQuantity(quantity)` | 计算购买总价 |
| `sellPriceForQuantity(quantity)` | 计算出售总价 |

---

## 9. 注意事项

1. **城市资金交易**：所有交易通过城市金库，玩家必须加入城市才能使用商店。

2. **市民购买权限**：`CITIZEN_ONLY` 物品玩家无法购买，只能由市民（NPC）通过建造供应系统购买。

3. **价格设置**：矿石类方块价格较高，防止玩家恶意刷钻石等贵重物品。

4. **背包满处理**：购买时背包满则物品掉落在地上。

5. **配置文件格式**：JSON 格式，物品键必须是完整的注册表键（如 `minecraft:oak_planks`）。

6. **默认商店自动创建**：首次加载时若 `default.json` 不存在，自动创建包含常用物品的默认商店。

7. **多商店支持**：可创建多个商店配置文件，通过 `/shop <商店名>` 打开不同商店。

8. **数量限制**：`unlimitedBuy/unlimitedSell` 为 `true` 时不限制单次购买/出售数量。

9. **出售价格**：`sellPrice` 为 0 的物品不支持出售。

10. **日志记录**：所有交易都有详细日志，便于排查问题。

---

## 附：模块依赖关系

```
SimUKraftExtra (主类)
 ├── Config                                    # 全局配置开关 (ENABLE_SHOP_SYSTEM)
 ├── shop.ShopService                          # 商店服务
 │     ├── ShopConfig                           # 配置管理
 │     ├── ShopItem                             # 物品数据模型
 │     └── feeding.SimuKraftCompat              # 反射主模组（城市余额、扣款、存款）
 ├── shop.ShopScreen                           # 商店界面
 ├── shop.ShopItemSelectScreen                 # 物品选择界面
 └── shop.commands.ShopCommand                 # /shop 指令
```